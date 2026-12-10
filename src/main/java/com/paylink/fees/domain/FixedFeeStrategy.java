package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Same fee for every amount (electricity and water: 2.50 EGP).
 */
public class FixedFeeStrategy implements FeeStrategy {

    private final BigDecimal fixedFee;

    public FixedFeeStrategy(BigDecimal fixedFee) {

        if (fixedFee == null || fixedFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Fixed fee cannot be negative");
        }

        this.fixedFee = fixedFee.setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive");
        }

        return fixedFee;
    }
}
