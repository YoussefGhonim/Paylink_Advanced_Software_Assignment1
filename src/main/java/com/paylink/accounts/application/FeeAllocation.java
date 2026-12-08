package com.paylink.accounts.application;

import java.math.BigDecimal;

public record FeeAllocation(
        BigDecimal totalFee,
        BigDecimal agentCommission,
        BigDecimal platformIncome) {
}
