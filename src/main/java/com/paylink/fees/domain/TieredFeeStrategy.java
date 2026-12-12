package com.paylink.fees.domain;

import java.math.BigDecimal;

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

        this.threshold = threshold;
        this.feeUpToThreshold =
                MoneyRules.requireNonNegativeFee(feeUpToThreshold, "Fee up to threshold");
        this.feeAboveThreshold =
                MoneyRules.requireNonNegativeFee(feeAboveThreshold, "Fee above threshold");
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        MoneyRules.requirePositiveAmount(amount);

        boolean upToThreshold = amount.compareTo(threshold) <= 0;

        return upToThreshold ? feeUpToThreshold : feeAboveThreshold;
    }
}
