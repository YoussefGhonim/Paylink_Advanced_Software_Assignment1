package com.paylink.billers.api;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Body of POST /api/billers/inquiry. inputData holds what the customer typed,
 * by field name, for example {"meter_number": "12345678901"}. amount is only
 * needed for services without bills (mobile recharge).
 */
public record BillInquiryRequest(
        @NotNull Long serviceId,
        Map<String, String> inputData,
        BigDecimal amount) {
}
