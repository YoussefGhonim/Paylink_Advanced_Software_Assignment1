package com.paylink.fees.domain;

import java.math.BigDecimal;

public class TieredFeeStrategy implements FeeStrategy {

    public TieredFeeStrategy(BigDecimal threshold, BigDecimal feeUpToThreshold, BigDecimal feeAboveThreshold) {
        // not implemented yet (TDD red step)
    }

    @Override
    public BigDecimal calculate(BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
