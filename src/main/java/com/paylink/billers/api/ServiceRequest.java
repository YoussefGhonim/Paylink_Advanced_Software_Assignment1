package com.paylink.billers.api;

import com.paylink.billers.application.NewInputField;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

/**
 * Body of POST /api/admin/billers/{code}/services (with input fields) and
 * PUT /api/admin/services/{id} (input fields ignored there).
 */
public record ServiceRequest(
        @NotBlank String name,
        @NotNull @Positive BigDecimal minAmount,
        @NotNull @Positive BigDecimal maxAmount,
        List<NewInputField> inputFields) {
}
