package com.paylink.payments.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PaymentTest {

    private Payment newPayment() {
        return new Payment(
                "PL-1001",            // reference
                10L,                  // customer id
                null,                 // no agent
                20L,                  // wallet id
                30L,                  // service id
                "key-1",              // idempotency key
                "hash-1",             // request hash
                "{\"meter\":\"123\"}", // input data
                new BigDecimal("350.00"),
                new BigDecimal("2.50"));
    }

    // ---------- creating a payment ----------

    @Test
    void shouldStartInitiatedWithLockedTotal() {

        Payment payment = newPayment();

        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
        assertEquals(new BigDecimal("350.00"), payment.getBillAmount());
        assertEquals(new BigDecimal("2.50"), payment.getFeeAmount());
        assertEquals(new BigDecimal("352.50"), payment.getTotalAmount());
        assertEquals(0, payment.getRetryCount());
    }

    @Test
    void shouldRecordCreationAsFirstEvent() {

        Payment payment = newPayment();

        List<PaymentEvent> events = payment.getEvents();

        assertEquals(1, events.size());
        assertNull(events.get(0).getFromState());
        assertEquals(PaymentStatus.INITIATED, events.get(0).getToState());
        assertEquals("Payment created", events.get(0).getReason());
    }

    @Test
    void shouldRejectInvalidValues() {

        // missing customer
        assertThrows(IllegalArgumentException.class, () -> new Payment(
                "PL-1", null, null, 20L, 30L, "key", "hash", null,
                new BigDecimal("350.00"), new BigDecimal("2.50")));

        // blank idempotency key
        assertThrows(IllegalArgumentException.class, () -> new Payment(
                "PL-1", 10L, null, 20L, 30L, " ", "hash", null,
                new BigDecimal("350.00"), new BigDecimal("2.50")));

        // zero bill amount
        assertThrows(IllegalArgumentException.class, () -> new Payment(
                "PL-1", 10L, null, 20L, 30L, "key", "hash", null,
                BigDecimal.ZERO, new BigDecimal("2.50")));

        // negative fee
        assertThrows(IllegalArgumentException.class, () -> new Payment(
                "PL-1", 10L, null, 20L, 30L, "key", "hash", null,
                new BigDecimal("350.00"), new BigDecimal("-1.00")));
    }

    @Test
    void shouldRejectAmountsWithMoreThanTwoDecimals() {

        assertThrows(IllegalArgumentException.class, () -> new Payment(
                "PL-1", 10L, null, 20L, 30L, "key", "hash", null,
                new BigDecimal("350.005"), new BigDecimal("2.50")));
    }

    // ---------- state changes ----------

    @Test
    void shouldCompleteAndRecordEveryStep() {

        Payment payment = newPayment();

        payment.holdFunds();
        payment.sendToBiller();
        payment.complete("ELC-777");

        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals("ELC-777", payment.getBillerReference());

        // created + 3 transitions
        assertEquals(4, payment.getEvents().size());
        assertEquals(PaymentStatus.SENT_TO_BILLER, payment.getEvents().get(3).getFromState());
        assertEquals(PaymentStatus.COMPLETED, payment.getEvents().get(3).getToState());
    }

    @Test
    void shouldKeepReasonWhenRejected() {

        Payment payment = newPayment();

        payment.reject("Daily limit of 5000.00 EGP would be exceeded");

        assertEquals(PaymentStatus.REJECTED, payment.getStatus());
        assertEquals("Daily limit of 5000.00 EGP would be exceeded",
                payment.getFailureReason());
    }

    @Test
    void shouldKeepReasonWhenFailedAndThenRefund() {

        Payment payment = newPayment();

        payment.holdFunds();
        payment.sendToBiller();
        payment.fail("Biller refused: account closed");
        payment.refund();

        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals("Biller refused: account closed", payment.getFailureReason());
        assertEquals(5, payment.getEvents().size());
    }

    @Test
    void shouldBecomeUnknownOnTimeout() {

        Payment payment = newPayment();

        payment.holdFunds();
        payment.sendToBiller();
        payment.markUnknown();

        assertEquals(PaymentStatus.UNKNOWN, payment.getStatus());
    }

    @Test
    void shouldChangeNothingWhenTransitionIsNotAllowed() {

        Payment payment = newPayment();

        // cannot complete a payment that was never sent to the biller
        assertThrows(InvalidPaymentTransitionException.class,
                () -> payment.complete("ELC-1"));

        assertEquals(PaymentStatus.INITIATED, payment.getStatus());
        assertNull(payment.getBillerReference());
        assertEquals(1, payment.getEvents().size());
    }

    @Test
    void shouldNotStoreReasonWhenRejectIsNotAllowed() {

        Payment payment = newPayment();
        payment.holdFunds();

        assertThrows(InvalidPaymentTransitionException.class,
                () -> payment.reject("Too late"));

        assertEquals(PaymentStatus.FUNDS_HELD, payment.getStatus());
        assertNull(payment.getFailureReason());
    }

    @Test
    void shouldNotAllowEditingEventsFromOutside() {

        Payment payment = newPayment();

        assertThrows(UnsupportedOperationException.class,
                () -> payment.getEvents().clear());
    }
}
