package com.paylink.fees.domain;

import java.math.BigDecimal;

public class FeeRule {

    public static FeeRule fixed(Long serviceId, BigDecimal fixedAmount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static FeeRule percentage(Long serviceId, BigDecimal percentage, BigDecimal minFee) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static FeeRule tiered(
            Long serviceId,
            BigDecimal tierThreshold,
            BigDecimal feeBelowThreshold,
            BigDecimal feeAboveThreshold) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public FeeType getFeeType() {
        return null;
    }

    public Long getServiceId() {
        return null;
    }

    public BigDecimal getFixedAmount() {
        return null;
    }

    public boolean isActive() {
        return false;
    }

    public void deactivate() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
