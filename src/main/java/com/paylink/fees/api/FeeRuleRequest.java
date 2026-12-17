package com.paylink.fees.api;

import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.domain.FeeType;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Body of POST /api/admin/fee-rules. Only the fields of the chosen
 * fee type are used, for example FIXED needs fixedAmount.
 */
public record FeeRuleRequest(
        @NotNull Long serviceId,
        @NotNull FeeType feeType,
        BigDecimal fixedAmount,
        BigDecimal percentage,
        BigDecimal minFee,
        BigDecimal tierThreshold,
        BigDecimal feeBelowThreshold,
        BigDecimal feeAboveThreshold) {

    public FeeRule toFeeRule() {

        if (feeType == null) {
            throw new IllegalArgumentException("Fee type is required");
        }

        return switch (feeType) {
            case FIXED -> FeeRule.fixed(serviceId, fixedAmount);
            case PERCENTAGE -> FeeRule.percentage(serviceId, percentage, minFee);
            case TIERED -> FeeRule.tiered(
                    serviceId, tierThreshold, feeBelowThreshold, feeAboveThreshold);
        };
    }
}
