package com.paylink.payments.domain;

/**
 * Initiated: fraud checks and the funds hold decide what happens next.
 */
class InitiatedState extends PaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.INITIATED;
    }

    @Override
    PaymentState holdFunds() {
        return new FundsHeldState();
    }

    @Override
    PaymentState reject() {
        return new RejectedState();
    }
}
