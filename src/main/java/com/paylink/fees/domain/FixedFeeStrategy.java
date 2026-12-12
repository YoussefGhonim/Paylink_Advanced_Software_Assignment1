package com.paylink.fees.domain;

import java.math.BigDecimal;

/**
 * Same fee for every amount (electricity and water: 2.50 EGP).
 */
public class FixedFeeStrategy implements FeeStrategy {

    private final BigDecimal fixedFee;

    public FixedFeeStrategy(BigDecimal fixedFee) {
        this.fixedFee = MoneyRules.requireNonNegativeFee(fixedFee, "Fixed fee");
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        MoneyRules.requirePositiveAmount(amount);

        return fixedFee;
    }
}
