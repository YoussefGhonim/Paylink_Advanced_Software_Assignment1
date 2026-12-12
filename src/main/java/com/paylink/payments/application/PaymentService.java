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

        validate(command);
        String requestHash = hash(command);

        // 1. Same key from the same customer = same payment (FR-10)
        Optional<Payment> existing = paymentRepository
                .findByCustomerIdAndIdempotencyKey(command.customerId(), command.idempotencyKey());

        if (existing.isPresent()) {
            return repeatOf(existing.get(), command, requestHash);
        }

        // 2. Service and customer
        String billerCode = billerCatalog.findBillerCode(command.serviceId())
                .orElseThrow(() -> new UnknownServiceException(command.serviceId()));

        CustomerInfo customer = customerDirectory.find(command.customerId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer not found: " + command.customerId()));

        // 3. Fee locked now (A-16), and 4. fraud checks before saving
        LocalDateTime now = LocalDateTime.now(clock);
        FraudLimits limits = settingsService.fraudLimits();

        BigDecimal fee = feeService.quoteFee(
                command.serviceId(), billerCode, command.billAmount(), now.toLocalDate());

        FraudCheckResult check = screen(command, customer, now, limits);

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
            return repeatOf(first, command, requestHash);
        }

        if (!check.approved()) {
            if (check.suspendAccount()) {
                customerDirectory.suspend(
                        command.customerId(),
                        now.plusMinutes(limits.suspensionMinutes()),
                        check.reason());
            }
            return reject(payment, check.reason());
        }

        // 6. Hold bill + fee before calling the biller
        boolean held = walletOperations.holdFunds(
                customer.walletId(), payment.getId(), payment.getTotalAmount(), actorOf(payment));

        if (!held) {
            return reject(payment, "Insufficient balance");
        }

        payment.holdFunds();
        payment = paymentRepository.save(payment);

        // 7. Send to the biller, 8. act on the answer
        payment.sendToBiller();
        payment = paymentRepository.save(payment);

        BillerResult billerResult = callBiller(payment, billerCode);

        return finish(applyBillerResult(payment, billerResult));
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

        boolean conclusive = result.outcome() == BillerOutcome.SUCCESS
                || result.outcome() == BillerOutcome.REFUSED;
        boolean firstTimeout = result.outcome() == BillerOutcome.TIMEOUT
                && status == PaymentStatus.SENT_TO_BILLER;

        // Still no conclusive answer: nothing changes, money stays held
        if (!conclusive && !firstTimeout) {
            return PaymentResult.from(payment);
        }

        return finish(applyBillerResult(payment, result));
    }

    // ---------- the steps ----------

    private static void validate(PayCommand command) {

        if (command == null || command.customerId() == null || command.serviceId() == null
                || command.idempotencyKey() == null || command.idempotencyKey().isBlank()
                || command.billAmount() == null || command.billAmount().signum() <= 0) {
            throw new IllegalArgumentException(
                    "Customer, service, idempotency key and a positive bill amount are required");
        }
    }

    /** The first result for a repeated request, or a conflict if the data differs (A-05). */
    private static PaymentResult repeatOf(Payment first, PayCommand command, String requestHash) {

        if (!first.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException(command.idempotencyKey());
        }

        return PaymentResult.from(first);
    }

    /** Fraud and limit checks (cycle 3), counted before this payment is saved. */
    private FraudCheckResult screen(
            PayCommand command,
            CustomerInfo customer,
            LocalDateTime now,
            FraudLimits limits) {

        BigDecimal spentToday = paymentRepository.sumSpentSince(
                command.customerId(), now.toLocalDate().atStartOfDay());

        long recentPayments = paymentRepository.countByCustomerIdAndCreatedAtAfter(
                command.customerId(), now.minusSeconds(limits.windowSeconds()));

        return new FraudScreening(limits).screen(new PaymentCheckRequest(
                command.billAmount(),
                !customer.canMakePayments(),
                customer.verified(),
                spentToday,
                (int) recentPayments));
    }

    private PaymentResult reject(Payment payment, String reason) {
        payment.reject(reason);
        return finish(payment);
    }

    private BillerResult callBiller(Payment payment, String billerCode) {

        try {
            BillerResult result = billerGateway.pay(new BillerPaymentRequest(
                    payment.getReference(),
                    billerCode,
                    payment.getServiceId(),
                    payment.getInputData(),
                    payment.getBillAmount()));

            return result != null ? result : BillerResult.timeout();

        } catch (RuntimeException e) {
            // We cannot know if the biller received it: treat as no answer
            LOG.warn("Biller call failed for payment {}: {}", payment.getReference(), e.getMessage());
            return BillerResult.timeout();
        }
    }

    /** Shared by pay() and handleBillerResult(): settle, refund or wait. */
    private Payment applyBillerResult(Payment payment, BillerResult result) {

        switch (result.outcome()) {
            case SUCCESS -> {
                walletOperations.settle(
                        payment.getId(),
                        payment.getWalletId(),
                        agentWalletOf(payment),
                        payment.getBillAmount(),
                        payment.getFeeAmount(),
                        settingsService.agentCommissionRate(),
                        actorOf(payment));
                payment.complete(result.billerReference());
            }
            case REFUSED -> {
                payment.fail(result.message() != null ? result.message() : "Refused by biller");
                walletOperations.releaseFunds(payment.getWalletId(), payment.getId(), actorOf(payment));
                payment.refund();
            }
            case TIMEOUT -> payment.markUnknown();
            case PENDING -> {
                // stays SentToBiller until the callback arrives (A-20)
            }
        }

        return payment;
    }

    /** Saves the payment, tells the customer, and builds the answer. */
    private PaymentResult finish(Payment payment) {

        Payment saved = paymentRepository.save(payment);
        notifySafely(saved);
        return PaymentResult.from(saved);
    }

    private Long actorOf(Payment payment) {
        return payment.getAgentId() != null ? payment.getAgentId() : payment.getCustomerId();
    }

    private Long agentWalletOf(Payment payment) {

        if (payment.getAgentId() == null) {
            return null;
        }

        return customerDirectory.find(payment.getAgentId())
                .orElseThrow(() -> new IllegalStateException("Agent not found: " + payment.getAgentId()))
                .walletId();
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
