package com.paylink.fraud.domain;

/**
 * Rejects payments from blocked or temporarily suspended accounts.
 */
class AccountStatusCheck extends FraudCheck {

    @Override
    FraudCheckResult evaluate(PaymentCheckRequest request) {

        if (request.accountBlocked()) {
            return FraudCheckResult.reject(
                    "Account is blocked or temporarily suspended");
        }

        return FraudCheckResult.approve();
    }
}
