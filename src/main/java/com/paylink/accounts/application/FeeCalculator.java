package com.paylink.accounts.application;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Component;

@Component
public class FeeCalculator {

    private static final BigDecimal AGENT_RATE =
            new BigDecimal("0.40");

    public FeeAllocation calculate(
            BigDecimal totalFee,
            boolean agentAssisted) {

        if (totalFee == null || totalFee.signum() < 0) {
            throw new IllegalArgumentException(
                    "Fee cannot be negative");
        }

        try {
            totalFee = totalFee.setScale(
                    2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Fee must have at most two decimal places");
        }

        if (totalFee.precision() > 19) {
            throw new IllegalArgumentException(
                    "Fee exceeds supported monetary range");
        }

        BigDecimal agentCommission =
                new BigDecimal("0.00");

        if (agentAssisted) {

            agentCommission = totalFee
                    .multiply(AGENT_RATE)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal platformIncome =
                totalFee.subtract(agentCommission);

        return new FeeAllocation(
                totalFee,
                agentCommission,
                platformIncome
        );
    }
}
