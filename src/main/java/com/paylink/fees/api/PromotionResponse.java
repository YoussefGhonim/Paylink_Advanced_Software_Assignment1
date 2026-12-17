package com.paylink.fees.api;

import com.paylink.fees.domain.FeePromotion;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PromotionResponse(
        Long id,
        String billerCode,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal feeOverride,
        boolean active) {

    public static PromotionResponse from(FeePromotion promotion) {
        return new PromotionResponse(
                promotion.getId(),
                promotion.getBillerCode(),
                promotion.getStartDate(),
                promotion.getEndDate(),
                promotion.getFeeOverride(),
                promotion.isActive());
    }
}
