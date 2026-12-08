package com.paylink.accounts.api;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.BalanceBucket;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LedgerEntryResponse(
        Long id,
        Long paymentId,
        LedgerEntryType entryType,
        BalanceBucket bucket,
        BigDecimal amount,
        String reason,
        LocalDateTime createdAt) {

    public static LedgerEntryResponse from(
            LedgerEntry entry) {

        return new LedgerEntryResponse(
                entry.getId(),
                entry.getPaymentId(),
                entry.getEntryType(),
                entry.getBucket(),
                entry.getAmount(),
                entry.getReason(),
                entry.getCreatedAt()
        );
    }
}
