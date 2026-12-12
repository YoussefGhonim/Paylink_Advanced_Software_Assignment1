package com.paylink.payments.domain;

/**
 * State pattern: each payment state is its own class and
 * overrides only the actions allowed from that state.
 * Every other action is rejected here, in one place.
 */
abstract class PaymentState {

    abstract PaymentStatus status();

    boolean isFinal() {
        return false;
    }

    PaymentState holdFunds() {
        throw notAllowed("hold funds for");
    }

    PaymentState reject() {
        throw notAllowed("reject");
    }

    PaymentState sendToBiller() {
        throw notAllowed("send to biller");
    }

    PaymentState complete() {
        throw notAllowed("complete");
    }

    PaymentState fail() {
        throw notAllowed("fail");
    }

    PaymentState markUnknown() {
        throw notAllowed("mark as unknown");
    }

    PaymentState refund() {
        throw notAllowed("refund");
    }

    static PaymentState of(PaymentStatus status) {

        return switch (status) {
            case INITIATED -> new InitiatedState();
            case FUNDS_HELD -> new FundsHeldState();
            case SENT_TO_BILLER -> new SentToBillerState();
            case UNKNOWN -> new UnknownState();
            case FAILED -> new FailedState();
            case COMPLETED -> new CompletedState();
            case REJECTED -> new RejectedState();
            case REFUNDED -> new RefundedState();
        };
    }

    private InvalidPaymentTransitionException notAllowed(String action) {
        return new InvalidPaymentTransitionException(status(), action);
    }
}
