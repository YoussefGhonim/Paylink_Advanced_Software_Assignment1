package com.paylink.reconciliation.domain;

import com.paylink.payments.domain.PaymentStatus;

/**
 * The reconciliation rules (brief 2.2 step 9, 2.5 and 2.7 hard case 7):
 * - Completed, Failed, Refunded and Rejected payments are never changed: differences are only flagged.
 * - An Unknown payment becomes Completed when the biller lists it as paid,
 *   and Failed (then Refunded) when the biller refused it or a COMPLETE file does not list it.
 * - An incomplete file cannot prove that the biller did not receive a payment (ERD note A-24).
 */
public final class ReconciliationRules {

    private ReconciliationRules() {
    }

    /** line or payment may be null (missing on that side), but not both. */
    public static Decision compare(SettlementLine line, PaymentRecord payment, boolean fileComplete) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
