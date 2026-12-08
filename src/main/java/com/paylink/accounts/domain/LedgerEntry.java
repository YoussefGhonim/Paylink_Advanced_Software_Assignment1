package com.paylink.accounts.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Column(name = "payment_id")
    private Long paymentId;

    @Column(name = "hold_id")
    private Long holdId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 30)
    private LedgerEntryType entryType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BalanceBucket bucket;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "funding_reference", length = 100)
private String fundingReference;

public LedgerEntry(
        Long walletId,
        Long paymentId,
        Long holdId,
        LedgerEntryType entryType,
        BalanceBucket bucket,
        BigDecimal amount,
        String reason,
        Long createdBy,
        String fundingReference) {

    this(
            walletId,
            paymentId,
            holdId,
            entryType,
            bucket,
            amount,
            reason,
            createdBy
    );

    this.fundingReference = fundingReference;
}
public String getFundingReference() {
    return fundingReference;
}

    protected LedgerEntry() {
    }

    public LedgerEntry(
            Long walletId,
            Long paymentId,
            Long holdId,
            LedgerEntryType entryType,
            BalanceBucket bucket,
            BigDecimal amount,
            String reason,
            Long createdBy) {

        if (amount == null || amount.signum() == 0) {
            throw new IllegalArgumentException(
                    "Ledger amount must not be zero");
        }

        this.walletId = walletId;
        this.paymentId = paymentId;
        this.holdId = holdId;
        this.entryType = entryType;
        this.bucket = bucket;
        this.amount = amount.setScale(
                2, java.math.RoundingMode.UNNECESSARY);
        this.reason = reason;
        this.createdBy = createdBy;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getWalletId() {
        return walletId;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public Long getHoldId() {
        return holdId;
    }

    public LedgerEntryType getEntryType() {
        return entryType;
    }

    public BalanceBucket getBucket() {
        return bucket;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
