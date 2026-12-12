package com.paylink.fraud.domain;

import java.math.BigDecimal;

public record PaymentCheckRequest(
        BigDecimal billAmount,
        boolean accountBlocked,
        boolean verifiedAccount,
        BigDecimal spentToday,
        int paymentsInWindow) {
}
