package com.paylink.payments.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * Body of POST /api/payments. customerId is only used when an agent pays
 * for a customer; a customer always pays for themselves.
 */
public record PayRequest(
        @NotNull Long serviceId,
        @NotNull @Positive BigDecimal billAmount,
        String inputData,
        Long customerId) {
}
