package com.paylink.fraud.domain;

/**
 * Rejects the payment and asks for a temporary suspension when the customer
 * makes more than the allowed number of payments in the window (FR-19).
 */
class VelocityCheck extends FraudCheck {

    private final FraudLimits limits;

    VelocityCheck(FraudLimits limits) {
        this.limits = limits;
    }

    @Override
    FraudCheckResult evaluate(PaymentCheckRequest request) {

        if (request.paymentsInWindow() >= limits.maxPaymentsPerWindow()) {
            return FraudCheckResult.rejectAndSuspend(
                    "Too many payments: more than " + limits.maxPaymentsPerWindow()
                            + " in " + limits.windowSeconds() + " seconds. Account suspended for "
                            + limits.suspensionMinutes() + " minutes");
        }

        return FraudCheckResult.approve();
    }
}
