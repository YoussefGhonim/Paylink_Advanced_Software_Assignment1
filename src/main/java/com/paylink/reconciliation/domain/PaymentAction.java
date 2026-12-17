package com.paylink.reconciliation.domain;

/** What reconciliation may do to a payment. Only Unknown payments are ever changed. */
public enum PaymentAction {
    /** Leave the payment as it is (differences are only flagged for support). */
    NONE,
    /** Unknown payment that the biller received: make it Completed. */
    CONFIRM,
    /** Unknown payment that the biller surely did not receive: make it Failed (then Refunded). */
    REFUSE
}
