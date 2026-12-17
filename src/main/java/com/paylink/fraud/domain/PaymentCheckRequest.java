package com.paylink.fraud.domain;

import java.math.BigDecimal;

/**
 * Everything the fraud checks need to know about one payment attempt.
 * spentToday is the bill amount of today's completed and held payments
 * (fees not included, decisions A-03 and A-04).
 * paymentsInWindow is how many payments the customer made in the last window.
 */
public record PaymentCheckRequest(
        BigDecimal billAmount,
        boolean accountBlocked,
        boolean verifiedAccount,
        BigDecimal spentToday,
        int paymentsInWindow) {

    public PaymentCheckRequest {

        if (billAmount == null) {
            throw new IllegalArgumentException("Bill amount is required");
        }

        if (spentToday == null || spentToday.signum() < 0) {
            throw new IllegalArgumentException("Spent today cannot be negative");
        }

        if (paymentsInWindow < 0) {
            throw new IllegalArgumentException("Payment count cannot be negative");
        }
    }
}
