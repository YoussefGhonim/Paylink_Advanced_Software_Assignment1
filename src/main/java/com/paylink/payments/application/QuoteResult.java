package com.paylink.payments.application;

import java.math.BigDecimal;

/**
 * The fee a customer would pay, shown before paying (FR-8).
 */
public record QuoteResult(
        Long serviceId,
        String billerCode,
        BigDecimal billAmount,
        BigDecimal fee,
        BigDecimal total) {
}
