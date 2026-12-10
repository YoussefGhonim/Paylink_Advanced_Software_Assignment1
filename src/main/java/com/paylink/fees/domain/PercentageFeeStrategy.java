package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A percentage of the amount with a minimum fee
 * (mobile top-up: 1.5%, minimum 1 EGP).
 */
public class PercentageFeeStrategy implements FeeStrategy {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final BigDecimal percentage;
    private final BigDecimal minimumFee;

    public PercentageFeeStrategy(BigDecimal percentage, BigDecimal minimumFee) {

        if (percentage == null || percentage.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Percentage must be positive");
        }

        if (minimumFee == null || minimumFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Minimum fee cannot be negative");
        }

        this.percentage = percentage;
        this.minimumFee = minimumFee.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive");
        }

        BigDecimal fee = amount
                .multiply(percentage)
                .divide(ONE_HUNDRED)
                .setScale(2, RoundingMode.HALF_UP);

        return fee.max(minimumFee);
    }
}
