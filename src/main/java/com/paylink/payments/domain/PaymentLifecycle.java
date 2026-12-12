package com.paylink.payments.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * Enforces the allowed payment state transitions (FR-11).
 */
public class PaymentLifecycle {

    private PaymentStatus status;
    private final List<PaymentTransition> transitions = new ArrayList<>();

    private PaymentLifecycle(PaymentStatus status) {
        this.status = status;
    }

    public static PaymentLifecycle start() {
        return new PaymentLifecycle(PaymentStatus.INITIATED);
    }

    public static PaymentLifecycle resume(PaymentStatus status) {

        if (status == null) {
            throw new IllegalArgumentException("Status is required");
        }

        return new PaymentLifecycle(status);
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public boolean isFinal() {
        return status == PaymentStatus.COMPLETED
                || status == PaymentStatus.REJECTED
                || status == PaymentStatus.REFUNDED;
    }

    public List<PaymentTransition> getTransitions() {
        return List.copyOf(transitions);
    }

    public void holdFunds() {

        if (status != PaymentStatus.INITIATED) {
            throw new InvalidPaymentTransitionException(status, "hold funds for");
        }

        moveTo(PaymentStatus.FUNDS_HELD, "Funds held");
    }

    public void reject(String reason) {

        requireReason(reason);

        if (status != PaymentStatus.INITIATED) {
            throw new InvalidPaymentTransitionException(status, "reject");
        }

        moveTo(PaymentStatus.REJECTED, reason);
    }

    public void sendToBiller() {

        if (status != PaymentStatus.FUNDS_HELD) {
            throw new InvalidPaymentTransitionException(status, "send to biller");
        }

        moveTo(PaymentStatus.SENT_TO_BILLER, "Sent to biller");
    }

    public void complete() {

        if (status != PaymentStatus.SENT_TO_BILLER
                && status != PaymentStatus.UNKNOWN) {
            throw new InvalidPaymentTransitionException(status, "complete");
        }

        moveTo(PaymentStatus.COMPLETED, "Biller confirmed payment");
    }

    public void fail(String reason) {

        requireReason(reason);

        if (status != PaymentStatus.SENT_TO_BILLER
                && status != PaymentStatus.UNKNOWN) {
            throw new InvalidPaymentTransitionException(status, "fail");
        }

        moveTo(PaymentStatus.FAILED, reason);
    }

    public void markUnknown() {

        if (status != PaymentStatus.SENT_TO_BILLER) {
            throw new InvalidPaymentTransitionException(status, "mark as unknown");
        }

        moveTo(PaymentStatus.UNKNOWN, "No answer from biller before timeout");
    }

    public void refund() {

        if (status != PaymentStatus.FAILED) {
            throw new InvalidPaymentTransitionException(status, "refund");
        }

        moveTo(PaymentStatus.REFUNDED, "Hold released");
    }

    private void requireReason(String reason) {

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required");
        }
    }

    private void moveTo(PaymentStatus next, String reason) {

        transitions.add(new PaymentTransition(status, next, reason));
        status = next;
    }
}
