package com.paylink.reconciliation.domain;

/** The outcome for one payment: the report result, what to do with the payment, and a note for support. */
public record Decision(ReconciliationResult result, PaymentAction action, String notes) {
}
