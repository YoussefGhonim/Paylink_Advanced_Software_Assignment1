package com.paylink.payments.domain;

/**
 * Sent to biller: waiting for confirmation, refusal or timeout.
 */
class SentToBillerState extends PaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.SENT_TO_BILLER;
    }

    @Override
    PaymentState complete() {
        return new CompletedState();
    }

    @Override
    PaymentState fail() {
        return new FailedState();
    }

    @Override
    PaymentState markUnknown() {
        return new UnknownState();
    }
}
