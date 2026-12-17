package com.paylink.billers.api;

import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/admin/billers. */
public record NewBillerRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull BillerCategory category,
        @NotNull BillerProtocol protocol) {
}
