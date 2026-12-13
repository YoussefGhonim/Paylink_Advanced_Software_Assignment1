package com.paylink.reconciliation.domain;

/** ERD: the result of comparing one payment. */
public enum ReconciliationResult {
    MATCHED,
    MISMATCH,
    MISSING_IN_PAYLINK,
    MISSING_IN_SETTLEMENT
}
