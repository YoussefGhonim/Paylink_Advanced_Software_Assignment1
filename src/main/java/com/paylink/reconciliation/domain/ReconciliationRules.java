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

    /** Every note that ends with this text is a difference that support must look at. */
    public static final String REVIEW_NOTE = "Support must review.";

    private ReconciliationRules() {
    }

    /** line or payment may be null (missing on that side), but not both. */
    public static Decision compare(SettlementLine line, PaymentRecord payment, boolean fileComplete) {
        if (line == null && payment == null) {
            throw new IllegalArgumentException("A settlement line or a payment is needed");
        }
        if (payment == null) {
            return flag(ReconciliationResult.MISSING_IN_PAYLINK,
                    "The biller lists payment " + line.reference() + " but PayLink does not have it");
        }
        if (line == null) {
            return missingInSettlement(payment, fileComplete);
        }
        return line.paid() ? paidByBiller(line, payment) : notPaidByBiller(line, payment);
    }

    private static Decision missingInSettlement(PaymentRecord payment, boolean fileComplete) {
        if (payment.status() == PaymentStatus.UNKNOWN) {
            if (fileComplete) {
                return new Decision(ReconciliationResult.MISSING_IN_SETTLEMENT, PaymentAction.REFUSE,
                        "Unknown payment is not in the complete settlement file: marked failed and refunded");
            }
            return flag(ReconciliationResult.MISSING_IN_SETTLEMENT,
                    "Unknown payment is not in the file, but the file is incomplete and cannot prove "
                            + "the biller did not receive it");
        }
        if (isNotPaid(payment.status())) {
            return new Decision(ReconciliationResult.MATCHED, PaymentAction.NONE,
                    "Not paid on both sides");
        }
        return flag(ReconciliationResult.MISSING_IN_SETTLEMENT,
                "PayLink has this payment as " + payment.status() + " but the biller does not list it");
    }

    private static Decision paidByBiller(SettlementLine line, PaymentRecord payment) {
        boolean sameAmount = line.amount().compareTo(payment.billAmount()) == 0;
        if (!sameAmount && (payment.status() == PaymentStatus.COMPLETED
                || payment.status() == PaymentStatus.UNKNOWN)) {
            return flag(ReconciliationResult.MISMATCH, "Amounts differ: biller " + line.amount()
                    + ", PayLink " + payment.billAmount());
        }
        if (payment.status() == PaymentStatus.COMPLETED) {
            return new Decision(ReconciliationResult.MATCHED, PaymentAction.NONE, "Paid on both sides");
        }
        if (payment.status() == PaymentStatus.UNKNOWN) {
            return new Decision(ReconciliationResult.MATCHED, PaymentAction.CONFIRM,
                    "Unknown payment confirmed by the settlement file: marked completed");
        }
        // hard case 7: for example the biller says paid, PayLink says Failed
        return flag(ReconciliationResult.MISMATCH,
                "The biller says PAID but PayLink has the payment as " + payment.status());
    }

    private static Decision notPaidByBiller(SettlementLine line, PaymentRecord payment) {
        if (isNotPaid(payment.status())) {
            return new Decision(ReconciliationResult.MATCHED, PaymentAction.NONE, "Not paid on both sides");
        }
        if (payment.status() == PaymentStatus.UNKNOWN) {
            return new Decision(ReconciliationResult.MATCHED, PaymentAction.REFUSE,
                    "The biller refused this unknown payment: marked failed and refunded");
        }
        return flag(ReconciliationResult.MISMATCH,
                "The biller says " + line.status() + " but PayLink has the payment as " + payment.status());
    }

    private static boolean isNotPaid(PaymentStatus status) {
        return status == PaymentStatus.FAILED || status == PaymentStatus.REFUNDED
                || status == PaymentStatus.REJECTED;
    }

    /** A difference that support must review; the payment is not changed. */
    private static Decision flag(ReconciliationResult result, String notes) {
        return new Decision(result, PaymentAction.NONE, notes + ". " + REVIEW_NOTE);
    }
}
