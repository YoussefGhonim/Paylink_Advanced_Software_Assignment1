package com.paylink.payments.domain;

/**
 * Failed: the biller refused or non-payment was established.
 * The only way out is releasing the hold (Refunded).
 */
class FailedState extends PaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.FAILED;
    }

    @Override
    PaymentState refund() {
        return new RefundedState();
    }
}
