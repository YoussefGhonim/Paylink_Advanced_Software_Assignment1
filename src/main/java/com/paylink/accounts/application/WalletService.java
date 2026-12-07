package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.audit.application.AuditService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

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

        throw new UnsupportedOperationException(
                "Wallet top-up not implemented yet");
    }
}
