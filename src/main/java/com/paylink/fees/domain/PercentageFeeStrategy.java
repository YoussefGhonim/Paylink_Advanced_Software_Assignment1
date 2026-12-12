package com.paylink.fees.domain;

import java.math.BigDecimal;

public class PercentageFeeStrategy implements FeeStrategy {

    public PercentageFeeStrategy(BigDecimal percentage, BigDecimal minimumFee) {
        // not implemented yet (TDD red step)
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
