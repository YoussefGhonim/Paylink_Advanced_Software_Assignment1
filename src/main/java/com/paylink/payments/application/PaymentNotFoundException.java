package com.paylink.payments.application;

/**
 * No payment has this reference.
 */
public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(String reference) {
        super("Payment not found: " + reference);
    }
}
