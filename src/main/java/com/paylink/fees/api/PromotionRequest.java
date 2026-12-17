package com.paylink.fees.api;

import com.paylink.fees.domain.FeePromotion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of POST /api/admin/promotions. feeOverride is usually 0.
 */
public record PromotionRequest(
        @NotBlank String billerCode,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull @PositiveOrZero BigDecimal feeOverride) {

    public FeePromotion toPromotion() {
        return new FeePromotion(billerCode, startDate, endDate, feeOverride);
    }
}
