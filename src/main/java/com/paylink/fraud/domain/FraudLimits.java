package com.paylink.fraud.domain;

import java.math.BigDecimal;

/**
 * Configurable fraud and limit values (FR-18, FR-19, FR-24).
 * Brief values: 5 to 10,000 per payment, 5,000 / 30,000 per day,
 * more than 5 payments in 60 seconds suspends for 10 minutes.
 */
public record FraudLimits(
        BigDecimal minPayment,
        BigDecimal maxPayment,
        BigDecimal basicDailyLimit,
        BigDecimal verifiedDailyLimit,
        int maxPaymentsPerWindow,
        int windowSeconds,
        int suspensionMinutes) {

    public FraudLimits {

        if (minPayment == null || minPayment.signum() <= 0
                || maxPayment == null || maxPayment.compareTo(minPayment) < 0) {
            throw new IllegalArgumentException(
                    "Payment limits must be positive and max must not be below min");
        }

        if (basicDailyLimit == null || basicDailyLimit.signum() <= 0
                || verifiedDailyLimit == null
                || verifiedDailyLimit.compareTo(basicDailyLimit) < 0) {
            throw new IllegalArgumentException(
                    "Daily limits must be positive and verified must not be below basic");
        }

        if (maxPaymentsPerWindow <= 0 || windowSeconds <= 0 || suspensionMinutes <= 0) {
            throw new IllegalArgumentException(
                    "Velocity settings must be positive");
        }
    }
}
