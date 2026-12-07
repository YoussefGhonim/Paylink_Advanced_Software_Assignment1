package com.paylink.accounts.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FeeCalculatorTest {

    private final FeeCalculator calculator =
            new FeeCalculator();

    @Test
    void shouldCalculateAgentCommission() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"), true);

        assertEquals(
                new BigDecimal("10.00"),
                result.totalFee());

        assertEquals(
                new BigDecimal("4.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("6.00"),
                result.platformIncome());
    }

    @Test
    void shouldAllocateFullFeeToPlatformWithoutAgent() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"), false);

        assertEquals(
                new BigDecimal("0.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("10.00"),
                result.platformIncome());
    }

    @Test
    void shouldHandleRoundingCorrectly() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("7.99"), true);

        assertEquals(
                new BigDecimal("3.20"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("4.79"),
                result.platformIncome());

        assertEquals(
                result.totalFee(),
                result.agentCommission()
                        .add(result.platformIncome()));
    }

    @Test
    void shouldHandleZeroFee() {

        FeeAllocation result = calculator.calculate(
                BigDecimal.ZERO, true);

        assertEquals(
                new BigDecimal("0.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("0.00"),
                result.platformIncome());
    }

    @Test
    void shouldRejectNegativeFee() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("-10.00"), true)
        );
    }

    @Test
    void shouldRejectInvalidDecimalFee() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("10.555"), true)
        );
    }
}
