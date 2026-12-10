package com.paylink.fees.domain;

import java.math.BigDecimal;

public class FixedFeeStrategy implements FeeStrategy {

    public FixedFeeStrategy(BigDecimal fixedFee) {
        // not implemented yet (TDD red step)
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
