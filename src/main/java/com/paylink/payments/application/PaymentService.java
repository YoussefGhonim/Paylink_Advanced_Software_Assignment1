package com.paylink.payments.application;

import com.paylink.fees.application.FeeService;
import com.paylink.fraud.domain.FraudCheckResult;
import com.paylink.fraud.domain.FraudLimits;
import com.paylink.fraud.domain.FraudScreening;
import com.paylink.fraud.domain.PaymentCheckRequest;
import com.paylink.payments.application.port.BillerCatalog;
import com.paylink.payments.application.port.BillerGateway;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.application.port.CustomerDirectory;
import com.paylink.payments.application.port.CustomerInfo;
import com.paylink.payments.application.port.PaymentNotifier;
import com.paylink.payments.application.port.WalletOperations;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.payments.infrastructure.PaymentRepository;
import com.paylink.settings.application.SettingsService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * Runs one bill payment from start to end (FR-9 to FR-12, FR-16 to FR-19).
 *
 * Not one big database transaction on purpose: the biller call can take
 * up to 10 seconds and must not keep database locks open, and a refused
 * hold must not roll back the Rejected status. Each step saves on its own.
 */
@Service
public class PaymentService {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final BillerCatalog billerCatalog;
    private final CustomerDirectory customerDirectory;
    private final WalletOperations walletOperations;
    private final BillerGateway billerGateway;
    private final PaymentNotifier notifier;
    private final FeeService feeService;
    private final SettingsService settingsService;
    private final Clock clock;

    public PaymentService(
            PaymentRepository paymentRepository,
            BillerCatalog billerCatalog,
            CustomerDirectory customerDirectory,
            WalletOperations walletOperations,
            BillerGateway billerGateway,
            PaymentNotifier notifier,
            FeeService feeService,
            SettingsService settingsService,
            Clock clock) {

        this.paymentRepository = paymentRepository;
        this.billerCatalog = billerCatalog;
        this.customerDirectory = customerDirectory;
        this.walletOperations = walletOperations;
        this.billerGateway = billerGateway;
        this.notifier = notifier;
        this.feeService = feeService;
        this.settingsService = settingsService;
        this.clock = clock;
    }

    public PaymentResult pay(PayCommand command) {

        if (command == null || command.customerId() == null || command.serviceId() == null
                || command.idempotencyKey() == null || command.idempotencyKey().isBlank()
                || command.billAmount() == null || command.billAmount().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Customer, service, idempotency key and a positive bill amount are required");
        }

        String requestHash = hash(command);

        // 1. Same key from the same customer = same payment (FR-10)
        Optional<Payment> existing = paymentRepository
                .findByCustomerIdAndIdempotencyKey(command.customerId(), command.idempotencyKey());

        if (existing.isPresent()) {
            if (!existing.get().getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(command.idempotencyKey());
            }
            return PaymentResult.from(existing.get());
        }

        // 2. Service and customer
        String billerCode = billerCatalog.findBillerCode(command.serviceId())
                .orElseThrow(() -> new UnknownServiceException(command.serviceId()));

        CustomerInfo customer = customerDirectory.find(command.customerId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found: " + command.customerId()));

        // 3. Fee, locked now (A-16)
        LocalDateTime now = LocalDateTime.now(clock);

        BigDecimal fee = feeService.quoteFee(
                command.serviceId(), billerCode, command.billAmount(), now.toLocalDate());

        // 4. Fraud and limit checks (cycle 3), counted before this payment is saved
        FraudLimits limits = settingsService.fraudLimits();

        BigDecimal spentToday = paymentRepository.sumSpentSince(
                command.customerId(), now.toLocalDate().atStartOfDay());

        long recentPayments = paymentRepository.countByCustomerIdAndCreatedAtAfter(
                command.customerId(), now.minusSeconds(limits.windowSeconds()));

        FraudCheckResult check = new FraudScreening(limits).screen(new PaymentCheckRequest(
                command.billAmount(),
                !customer.canMakePayments(),
                customer.verified(),
                spentToday,
                (int) recentPayments));

        // 5. Save the payment (Initiated)
        Payment payment = new Payment(
                newReference(),
                command.customerId(),
                command.agentId(),
                customer.walletId(),
                command.serviceId(),
                command.idempotencyKey(),
                requestHash,
                command.inputData(),
                command.billAmount(),
                fee);

        try {
            payment = paymentRepository.save(payment);
        } catch (DataIntegrityViolationException e) {
            // The same request arrived at the same moment and was saved first
            Payment first = paymentRepository
                    .findByCustomerIdAndIdempotencyKey(command.customerId(), command.idempotencyKey())
                    .orElseThrow(() -> e);

            if (!first.getRequestHash().equals(requestHash)) {
                throw new IdempotencyConflictException(command.idempotencyKey());
            }
            return PaymentResult.from(first);
        }

        if (!check.approved()) {
            payment.reject(check.reason());
            payment = paymentRepository.save(payment);

            if (check.suspendAccount()) {
                customerDirectory.suspend(
                        command.customerId(),
                        now.plusMinutes(limits.suspensionMinutes()),
                        check.reason());
            }

            notifySafely(payment);
            return PaymentResult.from(payment);
        }

        // 6. Hold bill + fee before calling the biller
        Long actorId = command.agentId() != null ? command.agentId() : command.customerId();

        boolean held = walletOperations.holdFunds(
                customer.walletId(), payment.getId(), payment.getTotalAmount(), actorId);

        if (!held) {
            payment.reject("Insufficient balance");
            payment = paymentRepository.save(payment);
            notifySafely(payment);
            return PaymentResult.from(payment);
        }

        payment.holdFunds();
        payment = paymentRepository.save(payment);

        // 7. Send to the biller
        payment.sendToBiller();
        payment = paymentRepository.save(payment);

        BillerResult billerResult;

        try {
            billerResult = billerGateway.pay(new BillerPaymentRequest(
                    payment.getReference(),
                    billerCode,
                    command.serviceId(),
                    command.inputData(),
                    payment.getBillAmount()));
        } catch (RuntimeException e) {
            // We cannot know if the biller received it: treat as no answer
            LOG.warn("Biller call failed for payment {}: {}", payment.getReference(), e.getMessage());
            billerResult = BillerResult.timeout();
        }

        if (billerResult == null) {
            billerResult = BillerResult.timeout();
        }

        // 8. Act on the biller's answer
        if (billerResult.outcome() == BillerOutcome.SUCCESS) {

            Long agentWalletId = null;

            if (payment.getAgentId() != null) {
                agentWalletId = customerDirectory.find(payment.getAgentId())
                        .orElseThrow(() -> new IllegalStateException("Agent not found"))
                        .walletId();
            }

            walletOperations.settle(
                    payment.getId(),
                    payment.getWalletId(),
                    agentWalletId,
                    payment.getBillAmount(),
                    payment.getFeeAmount(),
                    settingsService.agentCommissionRate(),
                    actorId);

            payment.complete(billerResult.billerReference());

        } else if (billerResult.outcome() == BillerOutcome.REFUSED) {

            String reason = billerResult.message() != null
                    ? billerResult.message()
                    : "Refused by biller";

            payment.fail(reason);
            walletOperations.releaseFunds(payment.getWalletId(), payment.getId(), actorId);
            payment.refund();

        } else if (billerResult.outcome() == BillerOutcome.TIMEOUT) {

            payment.markUnknown();
        }
        // PENDING: stays SentToBiller until the callback arrives (A-20)

        payment = paymentRepository.save(payment);

        notifySafely(payment);
        return PaymentResult.from(payment);
    }

    /**
     * A later answer for a payment: TopUpNet callback, retry query or
     * reconciliation (Member 3 and 4 call this).
     */
    public PaymentResult handleBillerResult(String reference, BillerResult result) {

        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new PaymentNotFoundException(reference));

        PaymentStatus status = payment.getStatus();

        // Already decided: a repeated callback is ignored and logged (hard case 6)
        if (status != PaymentStatus.SENT_TO_BILLER && status != PaymentStatus.UNKNOWN) {
            LOG.info("Ignored {} result for payment {} in state {}",
                    result.outcome(), reference, status);
            return PaymentResult.from(payment);
        }

        Long actorId = payment.getAgentId() != null ? payment.getAgentId() : payment.getCustomerId();

        if (result.outcome() == BillerOutcome.SUCCESS) {

            Long agentWalletId = null;

            if (payment.getAgentId() != null) {
                agentWalletId = customerDirectory.find(payment.getAgentId())
                        .orElseThrow(() -> new IllegalStateException("Agent not found"))
                        .walletId();
            }

            walletOperations.settle(
                    payment.getId(),
                    payment.getWalletId(),
                    agentWalletId,
                    payment.getBillAmount(),
                    payment.getFeeAmount(),
                    settingsService.agentCommissionRate(),
                    actorId);

            payment.complete(result.billerReference());

        } else if (result.outcome() == BillerOutcome.REFUSED) {

            String reason = result.message() != null ? result.message() : "Refused by biller";

            payment.fail(reason);
            walletOperations.releaseFunds(payment.getWalletId(), payment.getId(), actorId);
            payment.refund();

        } else if (result.outcome() == BillerOutcome.TIMEOUT && status == PaymentStatus.SENT_TO_BILLER) {

            payment.markUnknown();

        } else {
            // still no conclusive answer: nothing changes, money stays held
            return PaymentResult.from(payment);
        }

        payment = paymentRepository.save(payment);

        notifySafely(payment);
        return PaymentResult.from(payment);
    }

    private void notifySafely(Payment payment) {

        try {
            notifier.notifyCustomer(payment);
        } catch (RuntimeException e) {
            // A notification problem must never undo or block a payment (hard case 5)
            LOG.warn("Notification failed for payment {}: {}", payment.getReference(), e.getMessage());
        }
    }

    private static String newReference() {
        return "PL-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    /**
     * Fingerprint of the request, to spot the same key reused for different data (A-05).
     */
    private static String hash(PayCommand command) {

        String text = command.serviceId()
                + "|" + command.billAmount().stripTrailingZeros().toPlainString()
                + "|" + (command.inputData() == null ? "" : command.inputData())
                + "|" + command.agentId();

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
