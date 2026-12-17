package com.paylink.payments.domain;

/**
 * Unknown: the biller did not answer in time. Funds stay held and the
 * payment is never refunded automatically (refund() is not overridden).
 */
class UnknownState extends PaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.UNKNOWN;
    }

    @Override
    PaymentState complete() {
        return new CompletedState();
    }

    @Override
    PaymentState fail() {
        return new FailedState();
    }
}
