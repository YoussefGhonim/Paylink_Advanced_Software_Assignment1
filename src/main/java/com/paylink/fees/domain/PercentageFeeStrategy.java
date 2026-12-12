package com.paylink.fees.domain;

import java.math.BigDecimal;

/**
 * A percentage of the amount with a minimum fee
 * (mobile top-up: 1.5%, minimum 1 EGP).
 */
public class PercentageFeeStrategy implements FeeStrategy {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    private final BigDecimal rate;
    private final BigDecimal minimumFee;

    public PercentageFeeStrategy(BigDecimal percentage, BigDecimal minimumFee) {

        if (percentage == null || percentage.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Percentage must be positive");
        }

        // 1.5 (percent) is stored as the rate 0.015
        this.rate = percentage.divide(ONE_HUNDRED);
        this.minimumFee = MoneyRules.requireNonNegativeFee(minimumFee, "Minimum fee");
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        MoneyRules.requirePositiveAmount(amount);

        BigDecimal fee = MoneyRules.toMoney(amount.multiply(rate));

        return fee.max(minimumFee);
    }
}
