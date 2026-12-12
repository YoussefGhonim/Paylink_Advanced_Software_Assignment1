package com.paylink.payments.domain;

public class InvalidPaymentTransitionException extends RuntimeException {

    public InvalidPaymentTransitionException(PaymentStatus currentStatus, String action) {
        super("not implemented yet");
    }

    public PaymentStatus getCurrentStatus() {
        return null;
    }

    public String getAction() {
        return null;
    }
}
