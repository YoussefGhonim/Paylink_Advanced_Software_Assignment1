package com.paylink.payments.domain;

/**
 * One recorded state change (later saved as a payment_events row).
 */
public record PaymentTransition(
        PaymentStatus from,
        PaymentStatus to,
        String reason) {
}
