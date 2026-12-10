package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TieredFeeStrategyTest {

    // Internet: 2 EGP up to 200 EGP, 4 EGP above 200 EGP
    private final FeeStrategy strategy =
            new TieredFeeStrategy(
                    new BigDecimal("200.00"),
                    new BigDecimal("2.00"),
                    new BigDecimal("4.00"));

    @Test
    void shouldChargeLowerFeeUpToThreshold() {

        assertEquals(new BigDecimal("2.00"),
                strategy.calculate(new BigDecimal("150.00")));
    }

    @Test
    void shouldChargeLowerFeeExactlyAtThreshold() {

        assertEquals(new BigDecimal("2.00"),
                strategy.calculate(new BigDecimal("200.00")));
    }

    @Test
    void shouldChargeHigherFeeJustAboveThreshold() {

        assertEquals(new BigDecimal("4.00"),
                strategy.calculate(new BigDecimal("200.01")));

        assertEquals(new BigDecimal("4.00"),
                strategy.calculate(new BigDecimal("5000.00")));
    }

    @Test
    void shouldRejectMissingOrNonPositiveAmount() {

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(null));

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(new BigDecimal("-1.00")));
    }

    @Test
    void shouldRejectInvalidConfiguration() {

        assertThrows(IllegalArgumentException.class,
                () -> new TieredFeeStrategy(
                        BigDecimal.ZERO,
                        new BigDecimal("2.00"),
                        new BigDecimal("4.00")));

        assertThrows(IllegalArgumentException.class,
                () -> new TieredFeeStrategy(
                        new BigDecimal("200.00"),
                        new BigDecimal("-2.00"),
                        new BigDecimal("4.00")));
    }
}
