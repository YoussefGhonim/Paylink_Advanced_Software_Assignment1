package com.paylink.fees.api;

import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.domain.FeeType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FeeRuleResponse(
        Long id,
        Long serviceId,
        FeeType feeType,
        BigDecimal fixedAmount,
        BigDecimal percentage,
        BigDecimal minFee,
        BigDecimal tierThreshold,
        BigDecimal feeBelowThreshold,
        BigDecimal feeAboveThreshold,
        boolean active,
        LocalDateTime createdAt) {

    public static FeeRuleResponse from(FeeRule rule) {
        return new FeeRuleResponse(
                rule.getId(),
                rule.getServiceId(),
                rule.getFeeType(),
                rule.getFixedAmount(),
                rule.getPercentage(),
                rule.getMinFee(),
                rule.getTierThreshold(),
                rule.getFeeBelowThreshold(),
                rule.getFeeAboveThreshold(),
                rule.isActive(),
                rule.getCreatedAt());
    }
}
