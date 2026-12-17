package com.paylink.payments.domain;

/**
 * The states a payment can be in (requirements section 4).
 */
public enum PaymentStatus {
    INITIATED,
    FUNDS_HELD,
    SENT_TO_BILLER,
    COMPLETED,
    FAILED,
    UNKNOWN,
    REJECTED,
    REFUNDED
}
