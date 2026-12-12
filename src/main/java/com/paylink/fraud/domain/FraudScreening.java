package com.paylink.fraud.domain;

import java.math.BigDecimal;

/**
 * Runs the fraud and limit checks in order; the first failure wins.
 */
public class FraudScreening {

    private final FraudLimits limits;

    public FraudScreening(FraudLimits limits) {

        if (limits == null) {
            throw new IllegalArgumentException("Limits are required");
        }

        this.limits = limits;
    }

    public FraudCheckResult screen(PaymentCheckRequest request) {

        // 1. Blocked or suspended account
        if (request.accountBlocked()) {
            return FraudCheckResult.reject(
                    "Account is blocked or temporarily suspended");
        }

        // 2. Single payment limits
        BigDecimal amount = request.billAmount();

        if (amount.compareTo(limits.minPayment()) < 0
                || amount.compareTo(limits.maxPayment()) > 0) {
            return FraudCheckResult.reject(
                    "Amount must be between " + limits.minPayment()
                            + " and " + limits.maxPayment() + " EGP");
        }

        // 3. Daily limit (bill amount only)
        BigDecimal dailyLimit = request.verifiedAccount()
                ? limits.verifiedDailyLimit()
                : limits.basicDailyLimit();

        if (request.spentToday().add(amount).compareTo(dailyLimit) > 0) {
            return FraudCheckResult.reject(
                    "Daily limit of " + dailyLimit + " EGP would be exceeded");
        }

        // 4. Velocity: more than N payments in the window
        if (request.paymentsInWindow() >= limits.maxPaymentsPerWindow()) {
            return FraudCheckResult.rejectAndSuspend(
                    "Too many payments: more than " + limits.maxPaymentsPerWindow()
                            + " in " + limits.windowSeconds() + " seconds. Account suspended for "
                            + limits.suspensionMinutes() + " minutes");
        }

        return FraudCheckResult.approve();
    }
}
