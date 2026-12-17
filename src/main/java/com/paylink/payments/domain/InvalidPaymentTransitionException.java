package com.paylink.payments.domain;

/**
 * Thrown when an action is not allowed in the payment's current state.
 */
public class InvalidPaymentTransitionException extends RuntimeException {

    private final PaymentStatus currentStatus;
    private final String action;

    public InvalidPaymentTransitionException(PaymentStatus currentStatus, String action) {

        super("Cannot " + action + " a payment that is " + currentStatus);

        this.currentStatus = currentStatus;
        this.action = action;
    }

    public PaymentStatus getCurrentStatus() {
        return currentStatus;
    }

    public String getAction() {
        return action;
    }
}
