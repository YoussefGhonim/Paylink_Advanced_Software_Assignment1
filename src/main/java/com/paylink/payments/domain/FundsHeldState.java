package com.paylink.payments.domain;

/**
 * Funds held: bill + fee moved from available to held, biller not called yet.
 */
class FundsHeldState extends PaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.FUNDS_HELD;
    }

    @Override
    PaymentState sendToBiller() {
        return new SentToBillerState();
    }
}
