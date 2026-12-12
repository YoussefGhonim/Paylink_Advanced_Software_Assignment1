package com.paylink.fraud.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FraudScreeningTest {

    // The values from the brief; in the real app they come from configuration
    private final FraudLimits limits = new FraudLimits(
            new BigDecimal("5.00"),
            new BigDecimal("10000.00"),
            new BigDecimal("5000.00"),
            new BigDecimal("30000.00"),
            5,
            60,
            10);

    private final FraudScreening screening = new FraudScreening(limits);

    private PaymentCheckRequest basicRequest(String amount) {
        return new PaymentCheckRequest(
                new BigDecimal(amount), false, false, BigDecimal.ZERO, 0);
    }

    // ---------- happy path ----------

    @Test
    void shouldApproveNormalPayment() {

        FraudCheckResult result = screening.screen(basicRequest("350.00"));

        assertTrue(result.approved());
        assertFalse(result.suspendAccount());
    }

    // ---------- blocked / suspended account ----------

    @Test
    void shouldRejectBlockedOrSuspendedAccount() {

        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("350.00"), true, false, BigDecimal.ZERO, 0);

        FraudCheckResult result = screening.screen(request);

        assertFalse(result.approved());
        assertTrue(result.reason().contains("blocked"));
        assertFalse(result.suspendAccount());
    }

    // ---------- single payment limits (5 to 10,000) ----------

    @Test
    void shouldRejectAmountBelowMinimum() {

        FraudCheckResult result = screening.screen(basicRequest("4.99"));

        assertFalse(result.approved());
        assertTrue(result.reason().contains("between"));
    }

    @Test
    void shouldAcceptExactMinimumAndMaximumAmounts() {

        assertTrue(screening.screen(basicRequest("5.00")).approved());

        PaymentCheckRequest verifiedMax = new PaymentCheckRequest(
                new BigDecimal("10000.00"), false, true, BigDecimal.ZERO, 0);

        assertTrue(screening.screen(verifiedMax).approved());
    }

    @Test
    void shouldRejectAmountAboveMaximum() {

        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("10000.01"), false, true, BigDecimal.ZERO, 0);

        FraudCheckResult result = screening.screen(request);

        assertFalse(result.approved());
        assertTrue(result.reason().contains("between"));
    }

    // ---------- daily limits (bill amount only, decision A-03) ----------

    @Test
    void shouldAllowBasicAccountToReachDailyLimitExactly() {

        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("1000.00"), false, false, new BigDecimal("4000.00"), 0);

        assertTrue(screening.screen(request).approved());
    }

    @Test
    void shouldRejectBasicAccountOverDailyLimit() {

        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("1000.01"), false, false, new BigDecimal("4000.00"), 0);

        FraudCheckResult result = screening.screen(request);

        assertFalse(result.approved());
        assertTrue(result.reason().contains("Daily limit"));
    }

    @Test
    void shouldRejectSingleBasicPaymentAboveBasicDailyLimit() {

        // 6,000 is a valid single amount, but too much for a basic account per day
        FraudCheckResult result = screening.screen(basicRequest("6000.00"));

        assertFalse(result.approved());
        assertTrue(result.reason().contains("Daily limit"));
    }

    @Test
    void shouldUseHigherDailyLimitForVerifiedAccount() {

        PaymentCheckRequest withinLimit = new PaymentCheckRequest(
                new BigDecimal("1000.00"), false, true, new BigDecimal("29000.00"), 0);

        PaymentCheckRequest overLimit = new PaymentCheckRequest(
                new BigDecimal("1000.01"), false, true, new BigDecimal("29000.00"), 0);

        assertTrue(screening.screen(withinLimit).approved());
        assertFalse(screening.screen(overLimit).approved());
    }

    // ---------- velocity (more than 5 payments in 60 seconds) ----------

    @Test
    void shouldAllowFifthPaymentWithinOneMinute() {

        // 4 earlier payments in the last 60 seconds: this one is the 5th
        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("50.00"), false, false, BigDecimal.ZERO, 4);

        FraudCheckResult result = screening.screen(request);

        assertTrue(result.approved());
        assertFalse(result.suspendAccount());
    }

    @Test
    void shouldRejectSixthPaymentWithinOneMinuteAndSuspendAccount() {

        // 5 earlier payments in the last 60 seconds: this one is the 6th
        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("50.00"), false, false, BigDecimal.ZERO, 5);

        FraudCheckResult result = screening.screen(request);

        assertFalse(result.approved());
        assertTrue(result.suspendAccount());
        assertTrue(result.reason().contains("Too many payments"));
    }

    // ---------- order of checks ----------

    @Test
    void shouldStopAtFirstFailedCheck() {

        // Blocked AND too small AND too fast: only the first check's reason is reported
        PaymentCheckRequest request = new PaymentCheckRequest(
                new BigDecimal("1.00"), true, false, BigDecimal.ZERO, 9);

        FraudCheckResult result = screening.screen(request);

        assertFalse(result.approved());
        assertTrue(result.reason().contains("blocked"));
        assertFalse(result.suspendAccount());
    }

    // ---------- input validation ----------

    @Test
    void shouldRejectInvalidRequestValues() {

        assertThrows(IllegalArgumentException.class,
                () -> new PaymentCheckRequest(null, false, false, BigDecimal.ZERO, 0));

        assertThrows(IllegalArgumentException.class,
                () -> new PaymentCheckRequest(
                        new BigDecimal("50.00"), false, false, new BigDecimal("-1.00"), 0));

        assertThrows(IllegalArgumentException.class,
                () -> new PaymentCheckRequest(
                        new BigDecimal("50.00"), false, false, BigDecimal.ZERO, -1));
    }

    @Test
    void shouldRejectInvalidLimitConfiguration() {

        // maximum below minimum
        assertThrows(IllegalArgumentException.class,
                () -> new FraudLimits(
                        new BigDecimal("100.00"), new BigDecimal("50.00"),
                        new BigDecimal("5000.00"), new BigDecimal("30000.00"),
                        5, 60, 10));

        // verified daily limit below basic daily limit
        assertThrows(IllegalArgumentException.class,
                () -> new FraudLimits(
                        new BigDecimal("5.00"), new BigDecimal("10000.00"),
                        new BigDecimal("5000.00"), new BigDecimal("1000.00"),
                        5, 60, 10));

        // velocity values must be positive
        assertThrows(IllegalArgumentException.class,
                () -> new FraudLimits(
                        new BigDecimal("5.00"), new BigDecimal("10000.00"),
                        new BigDecimal("5000.00"), new BigDecimal("30000.00"),
                        0, 60, 10));
    }

    @Test
    void shouldRequireLimits() {

        assertThrows(IllegalArgumentException.class,
                () -> new FraudScreening(null));
    }
}
