package com.paylink.fees.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A configurable fee rule for one service (table fee_rules, FR-16, FR-24).
 * The amounts never change: to change a fee, an admin saves a new rule and
 * deactivates the old one, so old rules stay as history.
 */
@Entity
@Table(name = "fee_rules")
public class FeeRule {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service_id", nullable = false, updatable = false)
    private Long serviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false, length = 20, updatable = false)
    private FeeType feeType;

    @Column(name = "fixed_amount", precision = 19, scale = 2, updatable = false)
    private BigDecimal fixedAmount;

    @Column(precision = 5, scale = 2, updatable = false)
    private BigDecimal percentage;

    @Column(name = "min_fee", precision = 19, scale = 2, updatable = false)
    private BigDecimal minFee;

    @Column(name = "tier_threshold", precision = 19, scale = 2, updatable = false)
    private BigDecimal tierThreshold;

    @Column(name = "fee_below_threshold", precision = 19, scale = 2, updatable = false)
    private BigDecimal feeBelowThreshold;

    @Column(name = "fee_above_threshold", precision = 19, scale = 2, updatable = false)
    private BigDecimal feeAboveThreshold;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected FeeRule() {
    }

    private FeeRule(Long serviceId, FeeType feeType) {

        if (serviceId == null) {
            throw new IllegalArgumentException("Service is required");
        }

        this.serviceId = serviceId;
        this.feeType = feeType;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    public static FeeRule fixed(Long serviceId, BigDecimal fixedAmount) {

        requireNotNegative(fixedAmount, "Fixed amount");

        FeeRule rule = new FeeRule(serviceId, FeeType.FIXED);
        rule.fixedAmount = fixedAmount;
        return rule;
    }

    public static FeeRule percentage(Long serviceId, BigDecimal percentage, BigDecimal minFee) {

        if (percentage == null || percentage.signum() <= 0
                || percentage.compareTo(ONE_HUNDRED) > 0) {
            throw new IllegalArgumentException(
                    "Percentage must be above 0 and at most 100");
        }

        requireNotNegative(minFee, "Minimum fee");

        FeeRule rule = new FeeRule(serviceId, FeeType.PERCENTAGE);
        rule.percentage = percentage;
        rule.minFee = minFee;
        return rule;
    }

    public static FeeRule tiered(
            Long serviceId,
            BigDecimal tierThreshold,
            BigDecimal feeBelowThreshold,
            BigDecimal feeAboveThreshold) {

        if (tierThreshold == null || tierThreshold.signum() <= 0) {
            throw new IllegalArgumentException("Tier threshold must be positive");
        }

        requireNotNegative(feeBelowThreshold, "Fee up to threshold");
        requireNotNegative(feeAboveThreshold, "Fee above threshold");

        FeeRule rule = new FeeRule(serviceId, FeeType.TIERED);
        rule.tierThreshold = tierThreshold;
        rule.feeBelowThreshold = feeBelowThreshold;
        rule.feeAboveThreshold = feeAboveThreshold;
        return rule;
    }

    private static void requireNotNegative(BigDecimal value, String name) {

        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(name + " cannot be negative");
        }
    }

    public void deactivate() {
        this.active = false;
    }

    public Long getId() {
        return id;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public FeeType getFeeType() {
        return feeType;
    }

    public BigDecimal getFixedAmount() {
        return fixedAmount;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }

    public BigDecimal getMinFee() {
        return minFee;
    }

    public BigDecimal getTierThreshold() {
        return tierThreshold;
    }

    public BigDecimal getFeeBelowThreshold() {
        return feeBelowThreshold;
    }

    public BigDecimal getFeeAboveThreshold() {
        return feeAboveThreshold;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
