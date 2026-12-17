package com.paylink.fraud.domain;

/**
 * Chain of Responsibility: each check either rejects the payment
 * or passes it on to the next check in the chain.
 */
abstract class FraudCheck {

    private FraudCheck next;

    /**
     * Links the next check and returns it, so checks can be chained:
     * first.linkWith(second).linkWith(third).
     */
    FraudCheck linkWith(FraudCheck nextCheck) {
        this.next = nextCheck;
        return nextCheck;
    }

    FraudCheckResult check(PaymentCheckRequest request) {

        FraudCheckResult result = evaluate(request);

        if (!result.approved() || next == null) {
            return result;
        }

        return next.check(request);
    }

    abstract FraudCheckResult evaluate(PaymentCheckRequest request);
}
