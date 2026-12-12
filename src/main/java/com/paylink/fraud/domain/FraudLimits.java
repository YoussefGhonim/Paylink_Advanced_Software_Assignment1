package com.paylink.fraud.domain;

import java.math.BigDecimal;

public record FraudLimits(
        BigDecimal minPayment,
        BigDecimal maxPayment,
        BigDecimal basicDailyLimit,
        BigDecimal verifiedDailyLimit,
        int maxPaymentsPerWindow,
        int windowSeconds,
        int suspensionMinutes) {
}
