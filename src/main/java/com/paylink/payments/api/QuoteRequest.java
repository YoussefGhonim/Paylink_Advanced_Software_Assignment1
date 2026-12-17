package com.paylink.payments.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record QuoteRequest(
        @NotNull Long serviceId,
        @NotNull @Positive BigDecimal billAmount) {
}
