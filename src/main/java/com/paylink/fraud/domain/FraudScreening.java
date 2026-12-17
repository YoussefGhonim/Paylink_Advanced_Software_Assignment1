package com.paylink.fraud.domain;

/**
 * Builds the chain of fraud checks and runs it; the first failure wins.
 * To add a new rule: write one FraudCheck class and link it here.
 */
public class FraudScreening {

    private final FraudCheck firstCheck;

    public FraudScreening(FraudLimits limits) {

        if (limits == null) {
            throw new IllegalArgumentException("Limits are required");
        }

        firstCheck = new AccountStatusCheck();

        firstCheck
                .linkWith(new PaymentAmountCheck(limits))
                .linkWith(new DailyLimitCheck(limits))
                .linkWith(new VelocityCheck(limits));
    }

    public FraudCheckResult screen(PaymentCheckRequest request) {
        return firstCheck.check(request);
    }
}
