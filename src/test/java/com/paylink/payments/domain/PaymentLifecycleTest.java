package com.paylink.payments.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentLifecycleTest {

    @Test
    void shouldStartAsInitiated() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
        assertFalse(payment.isFinal());
        assertTrue(payment.getTransitions().isEmpty());
    }

    @Test
    void shouldCompleteWhenBillerConfirms() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        payment.holdFunds();
        payment.sendToBiller();
        payment.complete();

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertTrue(payment.isFinal());
    }

    @Test
    void shouldRecordEveryTransitionInOrder() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        payment.holdFunds();
        payment.sendToBiller();
        payment.complete();

        List<PaymentTransition> transitions = payment.getTransitions();

        assertEquals(3, transitions.size());

        assertEquals(PaymentStatus.INITIATED, transitions.get(0).from());
        assertEquals(PaymentStatus.FUNDS_HELD, transitions.get(0).to());

        assertEquals(PaymentStatus.FUNDS_HELD, transitions.get(1).from());
        assertEquals(PaymentStatus.SENT_TO_BILLER, transitions.get(1).to());

        assertEquals(PaymentStatus.SENT_TO_BILLER, transitions.get(2).from());
        assertEquals(PaymentStatus.COMPLETED, transitions.get(2).to());
    }

    @Test
    void shouldRejectFromInitiatedWithReason() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        payment.reject("Daily limit exceeded");

        assertEquals(PaymentStatus.REJECTED, payment.getStatus());
        assertTrue(payment.isFinal());
        assertEquals("Daily limit exceeded",
                payment.getTransitions().get(0).reason());
    }

    @Test
    void shouldRequireReasonForRejectionAndFailure() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        assertThrows(IllegalArgumentException.class,
                () -> payment.reject(" "));

        payment.holdFunds();
        payment.sendToBiller();

        assertThrows(IllegalArgumentException.class,
                () -> payment.fail(null));
    }

    @Test
    void shouldFailAndThenRefundWhenBillerRefuses() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        payment.holdFunds();
        payment.sendToBiller();
        payment.fail("Biller refused: account closed");

        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertFalse(payment.isFinal());

        payment.refund();

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertTrue(payment.isFinal());
    }

    @Test
    void shouldBecomeUnknownOnTimeoutAndLaterComplete() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        payment.holdFunds();
        payment.sendToBiller();
        payment.markUnknown();

        assertEquals(PaymentStatus.UNKNOWN, payment.getStatus());
        assertFalse(payment.isFinal());

        payment.complete();

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }

    @Test
    void shouldFailFromUnknownWhenNonPaymentIsEstablished() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.UNKNOWN);

        payment.fail("Reconciliation: no payment at biller");
        payment.refund();

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }

    @Test
    void shouldNeverRefundUnknownPaymentDirectly() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.UNKNOWN);

        assertThrows(InvalidPaymentTransitionException.class,
                payment::refund);

        assertEquals(PaymentStatus.UNKNOWN, payment.getStatus());
    }

    @Test
    void shouldNotSkipHoldingFunds() {

        PaymentLifecycle payment = PaymentLifecycle.start();

        assertThrows(InvalidPaymentTransitionException.class,
                payment::sendToBiller);
    }

    @Test
    void shouldNotCompleteBeforeSendingToBiller() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.FUNDS_HELD);

        assertThrows(InvalidPaymentTransitionException.class,
                payment::complete);
    }

    @Test
    void shouldNotRejectAfterFundsAreHeld() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.FUNDS_HELD);

        assertThrows(InvalidPaymentTransitionException.class,
                () -> payment.reject("Too late"));
    }

    @Test
    void shouldKeepCompletedPaymentCompletedOnDuplicateConfirmation() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.SENT_TO_BILLER);

        payment.complete();

        assertThrows(InvalidPaymentTransitionException.class,
                payment::complete);

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(1, payment.getTransitions().size());
    }

    @Test
    void shouldRejectEveryActionOnFinalStates() {

        for (PaymentStatus finalStatus : List.of(
                PaymentStatus.COMPLETED,
                PaymentStatus.REJECTED,
                PaymentStatus.REFUNDED)) {

            PaymentLifecycle payment = PaymentLifecycle.resume(finalStatus);

            assertTrue(payment.isFinal());

            assertThrows(InvalidPaymentTransitionException.class, payment::holdFunds);
            assertThrows(InvalidPaymentTransitionException.class, () -> payment.reject("x"));
            assertThrows(InvalidPaymentTransitionException.class, payment::sendToBiller);
            assertThrows(InvalidPaymentTransitionException.class, payment::complete);
            assertThrows(InvalidPaymentTransitionException.class, () -> payment.fail("x"));
            assertThrows(InvalidPaymentTransitionException.class, payment::markUnknown);
            assertThrows(InvalidPaymentTransitionException.class, payment::refund);

            assertEquals(finalStatus, payment.getStatus());
        }
    }

    @Test
    void shouldExplainInvalidTransition() {

        PaymentLifecycle payment = PaymentLifecycle.resume(PaymentStatus.COMPLETED);

        InvalidPaymentTransitionException error = assertThrows(
                InvalidPaymentTransitionException.class,
                payment::refund);

        assertEquals(PaymentStatus.COMPLETED, error.getCurrentStatus());
        assertEquals("refund", error.getAction());
        assertEquals("Cannot refund a payment that is COMPLETED",
                error.getMessage());
    }

    @Test
    void shouldRequireStatusWhenResuming() {

        assertThrows(IllegalArgumentException.class,
                () -> PaymentLifecycle.resume(null));
    }
}
