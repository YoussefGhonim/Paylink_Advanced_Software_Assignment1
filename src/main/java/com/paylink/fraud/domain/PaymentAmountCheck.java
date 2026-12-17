package com.paylink.fraud.domain;

import java.math.BigDecimal;

/**
 * Rejects single payments below the minimum or above the maximum (FR-18).
 */
class PaymentAmountCheck extends FraudCheck {

    private final FraudLimits limits;

    PaymentAmountCheck(FraudLimits limits) {
        this.limits = limits;
    }

    @Override
    FraudCheckResult evaluate(PaymentCheckRequest request) {

        BigDecimal amount = request.billAmount();

        if (amount.compareTo(limits.minPayment()) < 0
                || amount.compareTo(limits.maxPayment()) > 0) {
            return FraudCheckResult.reject(
                    "Amount must be between " + limits.minPayment()
                            + " and " + limits.maxPayment() + " EGP");
        }

        return FraudCheckResult.approve();
    }
}
