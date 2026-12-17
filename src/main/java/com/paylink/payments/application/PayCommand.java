package com.paylink.payments.application;

import java.math.BigDecimal;

/**
 * A request to pay a bill. agentId is null when the customer pays alone.
 */
public record PayCommand(
        Long customerId,
        Long agentId,
        Long serviceId,
        String idempotencyKey,
        BigDecimal billAmount,
        String inputData) {
}
