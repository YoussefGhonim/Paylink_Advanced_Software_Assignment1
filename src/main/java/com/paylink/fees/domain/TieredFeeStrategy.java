package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * One fee up to a threshold and another fee above it
 * (internet: 2 EGP up to 200 EGP, 4 EGP above).
 */
public class TieredFeeStrategy implements FeeStrategy {

    private final BigDecimal threshold;
    private final BigDecimal feeUpToThreshold;
    private final BigDecimal feeAboveThreshold;

    public TieredFeeStrategy(
            BigDecimal threshold,
            BigDecimal feeUpToThreshold,
            BigDecimal feeAboveThreshold) {

        if (threshold == null || threshold.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Threshold must be positive");
        }

        if (feeUpToThreshold == null || feeUpToThreshold.signum() < 0
                || feeAboveThreshold == null || feeAboveThreshold.signum() < 0) {
            throw new IllegalArgumentException(
                    "Tier fees cannot be negative");
        }

        this.threshold = threshold;
        this.feeUpToThreshold = feeUpToThreshold.setScale(2, RoundingMode.HALF_UP);
        this.feeAboveThreshold = feeAboveThreshold.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive");
        }

        if (amount.compareTo(threshold) <= 0) {
            return feeUpToThreshold;
        }

        return feeAboveThreshold;
    }
}
