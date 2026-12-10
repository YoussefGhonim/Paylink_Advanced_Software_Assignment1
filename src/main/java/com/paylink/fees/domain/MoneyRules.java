package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Shared money checks for the fee rules.
 * All fees are exact decimals with two places, rounded HALF_UP (decision A-08).
 */
final class MoneyRules {

    private MoneyRules() {
    }

    static BigDecimal toMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    static void requirePositiveAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Amount must be positive");
        }
    }

    static BigDecimal requireNonNegativeFee(BigDecimal fee, String name) {

        if (fee == null || fee.signum() < 0) {
            throw new IllegalArgumentException(
                    name + " cannot be negative");
        }

        return toMoney(fee);
    }
}
