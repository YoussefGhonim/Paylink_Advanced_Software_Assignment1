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
@Table(name = "wallet_holds")
public class WalletHold {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "wallet_id", nullable = false)
    private Long walletId;

    @Column(name = "payment_id", nullable = false, unique = true)
    private Long paymentId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HoldStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    protected WalletHold() {
    }

    public WalletHold(
            Long walletId,
            Long paymentId,
            BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Hold amount must be positive");
        }

        this.walletId = walletId;
        this.paymentId = paymentId;
        this.amount = amount.setScale(
                2, java.math.RoundingMode.UNNECESSARY);
        this.status = HoldStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
    }

    public void capture() {

        if (status != HoldStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active holds can be captured");
        }

        this.status = HoldStatus.CAPTURED;
        this.closedAt = LocalDateTime.now();
    }

    public void release() {

        if (status != HoldStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Only active holds can be released");
        }

        this.status = HoldStatus.RELEASED;
        this.closedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return status == HoldStatus.ACTIVE;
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

    public BigDecimal getAmount() {
        return amount;
    }

    public HoldStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }
}
