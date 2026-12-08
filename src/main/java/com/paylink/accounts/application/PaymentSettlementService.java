package com.paylink.accounts.application;

import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.HoldStatus;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.WalletHold;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.audit.application.AuditService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.TreeSet;
import java.util.Objects;
import java.util.List;

@Service
public class PaymentSettlementService {

    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final WalletHoldRepository holdRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final FeeCalculator feeCalculator;
    private final AuditService auditService;

    public PaymentSettlementService(
            WalletService walletService,
            WalletRepository walletRepository,
            WalletHoldRepository holdRepository,
            LedgerEntryRepository ledgerRepository,
            FeeCalculator feeCalculator,
            AuditService auditService) {

        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.holdRepository = holdRepository;
        this.ledgerRepository = ledgerRepository;
        this.feeCalculator = feeCalculator;
        this.auditService = auditService;
    }

   @Transactional
public FeeAllocation settleSuccessfulPayment(
        Long paymentId,
        Long customerWalletId,
        Long agentWalletId,
        Long platformWalletId,
        BigDecimal billAmount,
        BigDecimal serviceFee,
        BigDecimal commissionRate,
        Long actorId) {

        if (paymentId == null
                || customerWalletId == null
                || platformWalletId == null) {

            throw new IllegalArgumentException(
                    "Required settlement ID is missing");
        }

        if (billAmount == null || billAmount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Bill amount must be positive");
        }

        billAmount = billAmount.setScale(
                2, RoundingMode.UNNECESSARY);

        if (customerWalletId.equals(platformWalletId)
                || customerWalletId.equals(agentWalletId)
                || platformWalletId.equals(agentWalletId)) {

            throw new IllegalArgumentException(
                    "Settlement wallets must be different");
        }

      FeeAllocation allocation = feeCalculator.calculate(
        serviceFee,
        agentWalletId != null,
        commissionRate);

        lockWallets(
                customerWalletId,
                agentWalletId,
                platformWalletId);

        WalletHold hold = holdRepository
                .findByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment hold not found"));

        if (!hold.getWalletId().equals(customerWalletId)) {
            throw new IllegalStateException(
                    "Hold belongs to another wallet");
        }

        BigDecimal expectedAmount =
                billAmount.add(allocation.totalFee());

        if (hold.getAmount().compareTo(expectedAmount) != 0) {
            throw new IllegalStateException(
                    "Reserved amount does not match payment total");
        }

        if (hold.getStatus() == HoldStatus.CAPTURED) {

            validatePreviousSettlement(
                    paymentId,
                    agentWalletId,
                    platformWalletId,
                    allocation);

            return allocation;
        }

        if (hold.getStatus() != HoldStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Payment hold is not active");
        }

        walletService.captureFunds(
                customerWalletId,
                paymentId,
                actorId);

        if (agentWalletId != null) {

            creditFee(
                    agentWalletId,
                    paymentId,
                    hold.getId(),
                    allocation.agentCommission(),
                    LedgerEntryType.AGENT_COMMISSION,
                    actorId);
        }

        creditFee(
                platformWalletId,
                paymentId,
                hold.getId(),
                allocation.platformIncome(),
                LedgerEntryType.FEE_INCOME,
                actorId);

        return allocation;
    }

    private void lockWallets(
            Long customerWalletId,
            Long agentWalletId,
            Long platformWalletId) {

        TreeSet<Long> walletIds = new TreeSet<>();

        walletIds.add(customerWalletId);
        walletIds.add(platformWalletId);

        if (agentWalletId != null) {
            walletIds.add(agentWalletId);
        }

        for (Long walletId : walletIds) {

            Wallet wallet = walletRepository
                    .findByIdForUpdate(walletId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Settlement wallet not found"));

            if (walletId.equals(agentWalletId)
                    && wallet.getUser().getRole() != Role.AGENT) {

                throw new IllegalStateException(
                        "Invalid agent wallet");
            }

            if (walletId.equals(platformWalletId)
        && (wallet.getUser().getRole() != Role.FINANCE
        || !wallet.getUser().isPlatformAccount())) {

    throw new IllegalStateException(
            "Invalid platform wallet");
}

            if (walletId.equals(customerWalletId)
                    && wallet.getUser().getRole() != Role.CUSTOMER) {

                throw new IllegalStateException(
                        "Invalid customer wallet");
            }
        }
    }

    private void creditFee(
            Long walletId,
            Long paymentId,
            Long holdId,
            BigDecimal amount,
            LedgerEntryType type,
            Long actorId) {

        if (amount.signum() == 0) {
            return;
        }

        String reason = type == LedgerEntryType.AGENT_COMMISSION
                ? "Agent payment commission"
                : "PayLink fee income";

        LedgerEntry entry = new LedgerEntry(
                walletId,
                paymentId,
                holdId,
                type,
                BalanceBucket.AVAILABLE,
                amount,
                reason,
                actorId
        );

        ledgerRepository.save(entry);

        auditService.recordAction(
                actorId,
                type.name(),
                "WALLET",
                walletId,
                reason,
                null,
                "{\"paymentId\":" + paymentId
                        + ",\"amount\":"
                        + amount.toPlainString() + "}"
        );
    }

    private void validatePreviousSettlement(
            Long paymentId,
            Long agentWalletId,
            Long platformWalletId,
            FeeAllocation allocation) {

        List<LedgerEntry> entries =
                ledgerRepository
                        .findByPaymentIdOrderByCreatedAtAscIdAsc(
                                paymentId);

        validatePreviousCredit(
                entries,
                LedgerEntryType.AGENT_COMMISSION,
                agentWalletId,
                allocation.agentCommission());

        validatePreviousCredit(
                entries,
                LedgerEntryType.FEE_INCOME,
                platformWalletId,
                allocation.platformIncome());
    }

    private void validatePreviousCredit(
            List<LedgerEntry> entries,
            LedgerEntryType type,
            Long walletId,
            BigDecimal amount) {

        List<LedgerEntry> matchingEntries = entries.stream()
                .filter(entry -> entry.getEntryType() == type)
                .toList();

        if (amount.signum() == 0) {

            if (!matchingEntries.isEmpty()) {
                throw new IllegalStateException(
                        "Conflicting previous settlement");
            }

            return;
        }

        if (matchingEntries.size() != 1) {
            throw new IllegalStateException(
                    "Incomplete or duplicate settlement");
        }

        LedgerEntry entry = matchingEntries.get(0);

        if (!Objects.equals(entry.getWalletId(), walletId)
                || entry.getAmount().compareTo(amount) != 0
                || entry.getBucket() != BalanceBucket.AVAILABLE) {

            throw new IllegalStateException(
                    "Conflicting previous settlement");
        }
    }
}
