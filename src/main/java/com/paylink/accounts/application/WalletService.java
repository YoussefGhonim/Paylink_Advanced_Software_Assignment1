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

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "Top-up reason is required");
        }

        Wallet wallet = walletRepository
                .findByIdForUpdate(walletId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Wallet not found"));

        if (wallet.getUser().isBlocked()) {
            throw new IllegalStateException(
                    "Blocked customers cannot top up");
        }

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

        return entry;
    }
}
