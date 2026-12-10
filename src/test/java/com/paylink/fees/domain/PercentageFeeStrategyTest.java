package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PercentageFeeStrategyTest {

    // Mobile top-up: 1.5% of the amount, minimum 1 EGP
    private final FeeStrategy strategy =
            new PercentageFeeStrategy(
                    new BigDecimal("1.5"),
                    new BigDecimal("1.00"));

    @Test
    void shouldChargePercentageOfAmount() {

        assertEquals(new BigDecimal("15.00"),
                strategy.calculate(new BigDecimal("1000.00")));

        assertEquals(new BigDecimal("1.50"),
                strategy.calculate(new BigDecimal("100.00")));
    }

    @Test
    void shouldApplyMinimumFeeForSmallAmounts() {

        // 1.5% of 50 = 0.75, which is below the 1 EGP minimum
        assertEquals(new BigDecimal("1.00"),
                strategy.calculate(new BigDecimal("50.00")));
    }

    @Test
    void shouldRoundHalfUpToTwoDecimals() {

        // 1.5% of 123.45 = 1.85175 -> 1.85
        assertEquals(new BigDecimal("1.85"),
                strategy.calculate(new BigDecimal("123.45")));

        // 1.5% of 70.30 = 1.0545 -> 1.05
        assertEquals(new BigDecimal("1.05"),
                strategy.calculate(new BigDecimal("70.30")));

        // 1.5% of 99.70 = 1.4955 -> 1.50 (half up)
        assertEquals(new BigDecimal("1.50"),
                strategy.calculate(new BigDecimal("99.70")));
    }

    @Test
    void shouldRejectMissingOrNonPositiveAmount() {

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(null));

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(new BigDecimal("0.00")));
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(IllegalArgumentException.class,
                () -> new PercentageFeeStrategy(
                        BigDecimal.ZERO, new BigDecimal("1.00")));

        assertThrows(IllegalArgumentException.class,
                () -> new PercentageFeeStrategy(
                        new BigDecimal("1.5"), new BigDecimal("-1.00")));
    }
}
