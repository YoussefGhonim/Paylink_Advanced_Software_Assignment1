package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FixedFeeStrategyTest {

    private final FeeStrategy strategy =
            new FixedFeeStrategy(new BigDecimal("2.50"));

    @Test
    void shouldChargeFixedFeeForElectricityBill() {

        BigDecimal fee = strategy.calculate(
                new BigDecimal("350.00"));

        assertEquals(new BigDecimal("2.50"), fee);
    }

    @Test
    void shouldChargeSameFeeForAnyAmount() {

        assertEquals(new BigDecimal("2.50"),
                strategy.calculate(new BigDecimal("5.00")));

        assertEquals(new BigDecimal("2.50"),
                strategy.calculate(new BigDecimal("10000.00")));
    }

    @Test
    void shouldRejectMissingOrNonPositiveAmount() {

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(null));

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(BigDecimal.ZERO));

        assertThrows(IllegalArgumentException.class,
                () -> strategy.calculate(new BigDecimal("-10.00")));
    }

    @Test
    void shouldRejectNegativeFixedFee() {

        assertThrows(IllegalArgumentException.class,
                () -> new FixedFeeStrategy(new BigDecimal("-1.00")));
    }
}
