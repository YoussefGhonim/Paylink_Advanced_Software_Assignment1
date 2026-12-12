package com.paylink.fraud.domain;

/**
 * The outcome of the fraud checks. suspendAccount is true only when
 * the velocity rule was broken (the caller then suspends the account).
 */
public record FraudCheckResult(
        boolean approved,
        String reason,
        boolean suspendAccount) {

    public static FraudCheckResult approve() {
        return new FraudCheckResult(true, null, false);
    }

    public static FraudCheckResult reject(String reason) {
        return new FraudCheckResult(false, reason, false);
    }

    public static FraudCheckResult rejectAndSuspend(String reason) {
        return new FraudCheckResult(false, reason, true);
    }
}
