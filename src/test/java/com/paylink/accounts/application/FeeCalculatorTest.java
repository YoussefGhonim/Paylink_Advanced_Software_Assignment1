package com.paylink.accounts.application;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeCalculatorTest {

    private final FeeCalculator calculator =
            new FeeCalculator();

    private final BigDecimal rate =
            new BigDecimal("0.40");

    @Test
    void shouldCalculateAgentCommission() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"), true, rate);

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
                new BigDecimal("10.00"), false, rate);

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
                new BigDecimal("7.99"), true, rate);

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
                BigDecimal.ZERO, true, rate);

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
                        new BigDecimal("-10.00"),
                        true,
                        rate));
    }

    @Test
    void shouldRejectInvalidDecimalFee() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("10.555"),
                        true,
                        rate));
    }

    @Test
    void shouldAcceptDifferentCommissionRate() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"),
                true,
                new BigDecimal("0.25"));

        assertEquals(
                new BigDecimal("2.50"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("7.50"),
                result.platformIncome());
    }

    @Test
    void shouldRejectNegativeCommissionRate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("10.00"),
                        true,
                        new BigDecimal("-0.10")));
    }

    @Test
    void shouldRejectCommissionRateAboveOne() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("10.00"),
                        true,
                        new BigDecimal("1.10")));
    }

    @Test
    void shouldRejectMissingCommissionRate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculate(
                        new BigDecimal("10.00"),
                        true,
                        null));
    }

    @Test
    void shouldAcceptZeroCommissionRate() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"),
                true,
                BigDecimal.ZERO);

        assertEquals(
                new BigDecimal("0.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("10.00"),
                result.platformIncome());
    }

    @Test
    void shouldAcceptFullCommissionRate() {

        FeeAllocation result = calculator.calculate(
                new BigDecimal("10.00"),
                true,
                BigDecimal.ONE);

        assertEquals(
                new BigDecimal("10.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("0.00"),
                result.platformIncome());
    }
}
