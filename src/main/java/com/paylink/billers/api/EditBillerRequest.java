package com.paylink.billers.api;

import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/admin/billers/{code}. The code itself never changes. */
public record EditBillerRequest(
        @NotBlank String name,
        @NotNull BillerCategory category,
        @NotNull BillerProtocol protocol) {
}
