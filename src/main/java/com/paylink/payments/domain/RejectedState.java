package com.paylink.payments.domain;

class RejectedState extends FinalPaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.REJECTED;
    }
}
