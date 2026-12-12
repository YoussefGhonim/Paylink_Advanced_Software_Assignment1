package com.paylink.payments.domain;

class RefundedState extends FinalPaymentState {

    @Override
    PaymentStatus status() {
        return PaymentStatus.REFUNDED;
    }
}
