package com.paylink.reconciliation.domain;

import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconciliationRulesTest {

    private static final boolean COMPLETE = true;
    private static final boolean INCOMPLETE = false;

    private SettlementLine paid(String amount) {
        return new SettlementLine("PL-1", new BigDecimal(amount), "PAID");
    }

    private SettlementLine refused() {
        return new SettlementLine("PL-1", new BigDecimal("350.00"), "REFUSED");
    }

    private PaymentRecord payment(PaymentStatus status) {
        return new PaymentRecord(1L, "PL-1", status, new BigDecimal("350.00"));
    }

    private void assertDecision(Decision decision, ReconciliationResult result, PaymentAction action) {
        assertEquals(result, decision.result());
        assertEquals(action, decision.action());
    }

    @Test
    void paidOnBothSidesWithTheSameAmountMatches() {
        Decision decision = ReconciliationRules.compare(paid("350"), payment(PaymentStatus.COMPLETED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MATCHED, PaymentAction.NONE);
    }

    @Test
    void differentAmountIsAMismatchForSupport() {
        Decision decision = ReconciliationRules.compare(paid("300.00"), payment(PaymentStatus.COMPLETED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISMATCH, PaymentAction.NONE);
        assertTrue(decision.notes().contains("Amounts differ: biller 300.00, PayLink 350.00"));
        assertTrue(decision.notes().contains("Support must review"));
    }

    @Test
    void hardCase7_billerSaysPaidButPaylinkHasFailed_isFlaggedAndNotChanged() {
        Decision decision = ReconciliationRules.compare(paid("350.00"), payment(PaymentStatus.FAILED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISMATCH, PaymentAction.NONE);
        assertTrue(decision.notes().contains("PayLink has the payment as FAILED"));
        assertTrue(decision.notes().contains("Support must review"));
    }

    @Test
    void billerSaysPaidButPaylinkRefundedIsAlsoOnlyFlagged() {
        Decision decision = ReconciliationRules.compare(paid("350.00"), payment(PaymentStatus.REFUNDED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISMATCH, PaymentAction.NONE);
    }

    @Test
    void unknownPaymentThatTheBillerListsAsPaidIsConfirmed() {
        Decision decision = ReconciliationRules.compare(paid("350.00"), payment(PaymentStatus.UNKNOWN), COMPLETE);

        assertDecision(decision, ReconciliationResult.MATCHED, PaymentAction.CONFIRM);
    }

    @Test
    void unknownPaymentWithADifferentAmountIsNotConfirmed() {
        Decision decision = ReconciliationRules.compare(paid("100.00"), payment(PaymentStatus.UNKNOWN), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISMATCH, PaymentAction.NONE);
    }

    @Test
    void unknownPaymentThatTheBillerRefusedIsMadeFailed() {
        Decision decision = ReconciliationRules.compare(refused(), payment(PaymentStatus.UNKNOWN), COMPLETE);

        assertDecision(decision, ReconciliationResult.MATCHED, PaymentAction.REFUSE);
    }

    @Test
    void refusedOnBothSidesMatches() {
        Decision decision = ReconciliationRules.compare(refused(), payment(PaymentStatus.FAILED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MATCHED, PaymentAction.NONE);
    }

    @Test
    void billerRefusedButPaylinkCompletedIsAMismatch() {
        Decision decision = ReconciliationRules.compare(refused(), payment(PaymentStatus.COMPLETED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISMATCH, PaymentAction.NONE);
        assertTrue(decision.notes().contains("The biller says REFUSED"));
    }

    @Test
    void paymentThatPaylinkDoesNotHaveIsMissingInPaylink() {
        Decision decision = ReconciliationRules.compare(paid("350.00"), null, COMPLETE);

        assertDecision(decision, ReconciliationResult.MISSING_IN_PAYLINK, PaymentAction.NONE);
    }

    @Test
    void unknownPaymentMissingFromACompleteFileIsMadeFailed() {
        Decision decision = ReconciliationRules.compare(null, payment(PaymentStatus.UNKNOWN), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISSING_IN_SETTLEMENT, PaymentAction.REFUSE);
    }

    @Test
    void unknownPaymentMissingFromAnIncompleteFileIsNotChanged() {
        Decision decision = ReconciliationRules.compare(null, payment(PaymentStatus.UNKNOWN), INCOMPLETE);

        assertDecision(decision, ReconciliationResult.MISSING_IN_SETTLEMENT, PaymentAction.NONE);
        assertTrue(decision.notes().contains("incomplete"));
    }

    @Test
    void completedPaymentMissingFromTheFileIsFlagged() {
        Decision decision = ReconciliationRules.compare(null, payment(PaymentStatus.COMPLETED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MISSING_IN_SETTLEMENT, PaymentAction.NONE);
    }

    @Test
    void failedPaymentMissingFromTheFileMatches() {
        Decision decision = ReconciliationRules.compare(null, payment(PaymentStatus.FAILED), COMPLETE);

        assertDecision(decision, ReconciliationResult.MATCHED, PaymentAction.NONE);
    }

    @Test
    void needsALineOrAPayment() {
        assertThrows(IllegalArgumentException.class, () -> ReconciliationRules.compare(null, null, COMPLETE));
    }
}
