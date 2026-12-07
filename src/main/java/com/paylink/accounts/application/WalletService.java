package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.domain.Wallet;

import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.audit.application.AuditService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerRepository;
    private final WalletHoldRepository holdRepository;
    private final AuditService auditService;

    public WalletService(
            WalletRepository walletRepository,
            LedgerEntryRepository ledgerRepository,
            WalletHoldRepository holdRepository,
            AuditService auditService) {

        this.walletRepository = walletRepository;
        this.ledgerRepository = ledgerRepository;
        this.holdRepository = holdRepository;
        this.auditService = auditService;
    }

    @Transactional
    public LedgerEntry topUp(
            Long walletId,
            BigDecimal amount,
            Long actorId,
            String reason) {

        amount = validateAmount(amount);

        validateReason(reason);

        Wallet wallet = getLockedWallet(walletId);

        validateWalletStatus(wallet);

        LedgerEntry entry = new LedgerEntry(
                walletId,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                amount,
                reason,
                actorId
        );

        entry = ledgerRepository.save(entry);

        recordTopUpAudit(
                walletId, amount, actorId, reason);

        return entry;
    }

    private BigDecimal validateAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Top-up amount must be positive");
        }

        try {
            amount = amount.setScale(
                    2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Amount must have at most two decimal places");
        }

        if (amount.precision() > 19) {
            throw new IllegalArgumentException(
                    "Amount exceeds supported monetary range");
        }

        return amount;
    }

    private void validateReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Top-up reason is required");
        }
    }

    private Wallet getLockedWallet(Long walletId) {

        return walletRepository
                .findByIdForUpdate(walletId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Wallet not found"));
    }

    private void validateWalletStatus(Wallet wallet) {

        if (wallet.getUser().isBlocked()) {
            throw new IllegalStateException(
                    "Blocked customers cannot top up");
        }
    }

    private void recordTopUpAudit(
            Long walletId,
            BigDecimal amount,
            Long actorId,
            String reason) {

        auditService.recordAction(
                actorId,
                "WALLET_TOP_UP",
                "WALLET",
                walletId,
                reason,
                null,
                "{\"amount\":" + amount.toPlainString()
                        + ",\"bucket\":\"AVAILABLE\"}"
        );
    }
    @Transactional
public WalletBalance getBalance(Long walletId) {

    Wallet wallet = getLockedWallet(walletId);

    BigDecimal availableBalance =
            ledgerRepository.calculateBalance(
                    walletId,
                    BalanceBucket.AVAILABLE);

    BigDecimal heldBalance =
            ledgerRepository.calculateBalance(
                    walletId,
                    BalanceBucket.HELD);

    return new WalletBalance(
            walletId,
            wallet.getCurrency(),
            availableBalance,
            heldBalance
    );
}

@Transactional(readOnly = true)
public List<LedgerEntry> getTransactionHistory(
        Long walletId) {

    if (!walletRepository.existsById(walletId)) {
        throw new IllegalArgumentException(
                "Wallet not found");
    }

    return ledgerRepository
            .findByWalletIdOrderByCreatedAtDescIdDesc(
                    walletId);
}

}
