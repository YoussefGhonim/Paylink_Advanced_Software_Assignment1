package com.paylink.payments.domain;

class CompletedState extends FinalPaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.COMPLETED;
    }
}
