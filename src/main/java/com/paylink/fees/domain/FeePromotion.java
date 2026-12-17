package com.paylink.fees.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * A saved promotion (table promotions). toPromotion() turns it into the
 * Promotion used by FeePolicy in cycle 1.
 */
@Entity
@Table(name = "promotions")
public class FeePromotion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "biller_code", nullable = false, length = 30)
    private String billerCode;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "fee_override", nullable = false, precision = 19, scale = 2)
    private BigDecimal feeOverride;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FeePromotion() {
    }

    public FeePromotion(
            String billerCode,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal feeOverride) {

        // Reuse the cycle 1 rules: Promotion rejects bad dates and negative fees
        new Promotion(billerCode, startDate, endDate, feeOverride);

        this.billerCode = billerCode;
        this.startDate = startDate;
        this.endDate = endDate;
        this.feeOverride = feeOverride;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public Promotion toPromotion() {
        return new Promotion(billerCode, startDate, endDate, feeOverride);
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public String getBillerCode() {
        return billerCode;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getFeeOverride() {
        return feeOverride;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
