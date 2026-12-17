package com.paylink.fraud.domain;

import java.math.BigDecimal;

/**
 * Rejects payments that would push today's total over the account's
 * daily limit (FR-18). Counts the bill amount only (decision A-03).
 */
class DailyLimitCheck extends FraudCheck {

    private final FraudLimits limits;

    DailyLimitCheck(FraudLimits limits) {
        this.limits = limits;
    }

    @Override
    FraudCheckResult evaluate(PaymentCheckRequest request) {

        BigDecimal dailyLimit = request.verifiedAccount()
                ? limits.verifiedDailyLimit()
                : limits.basicDailyLimit();

        BigDecimal totalAfterPayment = request.spentToday().add(request.billAmount());

        if (totalAfterPayment.compareTo(dailyLimit) > 0) {
            return FraudCheckResult.reject(
                    "Daily limit of " + dailyLimit + " EGP would be exceeded");
        }

        return FraudCheckResult.approve();
    }
}
