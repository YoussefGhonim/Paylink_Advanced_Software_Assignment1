package com.paylink.payments.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Enforces the allowed payment state transitions (FR-11).
 * The current state object decides which actions are allowed;
 * this class only records the transitions.
 */
public class PaymentLifecycle {

    private PaymentState state;
    private final List<PaymentTransition> transitions = new ArrayList<>();

    private PaymentLifecycle(PaymentState state) {
        this.state = state;
    }

    public static PaymentLifecycle start() {
        return new PaymentLifecycle(new InitiatedState());
    }

    public static PaymentLifecycle resume(PaymentStatus status) {

        if (status == null) {
            throw new IllegalArgumentException("Status is required");
        }

        return new PaymentLifecycle(PaymentState.of(status));
    }

    public PaymentStatus getStatus() {
        return state.status();
    }

    public boolean isFinal() {
        return state.isFinal();
    }

    public List<PaymentTransition> getTransitions() {
        return List.copyOf(transitions);
    }

    public void holdFunds() {
        moveTo(state.holdFunds(), "Funds held");
    }

    public void reject(String reason) {
        requireReason(reason);
        moveTo(state.reject(), reason);
    }

    public void sendToBiller() {
        moveTo(state.sendToBiller(), "Sent to biller");
    }

    public void complete() {
        moveTo(state.complete(), "Biller confirmed payment");
    }

    public void fail(String reason) {
        requireReason(reason);
        moveTo(state.fail(), reason);
    }

    public void markUnknown() {
        moveTo(state.markUnknown(), "No answer from biller before timeout");
    }

    public void refund() {
        moveTo(state.refund(), "Hold released");
    }

    private void requireReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required");
        }
    }

    private void moveTo(PaymentState next, String reason) {

        transitions.add(new PaymentTransition(state.status(), next.status(), reason));
        state = next;
    }
}
