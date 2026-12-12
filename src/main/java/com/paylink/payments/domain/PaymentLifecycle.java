package com.paylink.payments.domain;

import java.util.List;

public class PaymentLifecycle {

    public static PaymentLifecycle start() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public static PaymentLifecycle resume(PaymentStatus status) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public PaymentStatus getStatus() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isFinal() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<PaymentTransition> getTransitions() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void holdFunds() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void reject(String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void sendToBiller() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void complete() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void fail(String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void markUnknown() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void refund() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
