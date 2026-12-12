package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeStrategyFactoryTest {

    @Test
    void shouldBuildFixedStrategyFromFixedRule() {

        FeeStrategy strategy = FeeStrategyFactory.create(
                FeeRule.fixed(1L, new BigDecimal("2.50")));

        assertEquals(new BigDecimal("2.50"),
                strategy.calculate(new BigDecimal("350.00")));
    }

    @Test
    void shouldBuildPercentageStrategyFromPercentageRule() {

        FeeStrategy strategy = FeeStrategyFactory.create(
                FeeRule.percentage(2L, new BigDecimal("1.5"), new BigDecimal("1.00")));

        assertEquals(new BigDecimal("15.00"),
                strategy.calculate(new BigDecimal("1000.00")));

        // minimum fee still applies
        assertEquals(new BigDecimal("1.00"),
                strategy.calculate(new BigDecimal("50.00")));
    }

    @Test
    void shouldBuildTieredStrategyFromTieredRule() {

        FeeStrategy strategy = FeeStrategyFactory.create(
                FeeRule.tiered(3L, new BigDecimal("200.00"),
                        new BigDecimal("2.00"), new BigDecimal("4.00")));

        assertEquals(new BigDecimal("2.00"),
                strategy.calculate(new BigDecimal("200.00")));

        assertEquals(new BigDecimal("4.00"),
                strategy.calculate(new BigDecimal("200.01")));
    }

    @Test
    void shouldRequireRule() {

        assertThrows(IllegalArgumentException.class,
                () -> FeeStrategyFactory.create(null));
    }
}
