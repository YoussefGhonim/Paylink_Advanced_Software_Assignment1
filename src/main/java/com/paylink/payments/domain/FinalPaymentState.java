package com.paylink.payments.domain;

/**
 * Base for final states: no action is overridden, so every
 * transition is rejected.
 */
abstract class FinalPaymentState extends PaymentState {

    @Override
    boolean isFinal() {
        return true;
    }
}
