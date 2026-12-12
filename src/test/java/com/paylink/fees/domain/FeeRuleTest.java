package com.paylink.fees.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeeRuleTest {

    @Test
    void shouldCreateActiveFixedRule() {

        FeeRule rule = FeeRule.fixed(1L, new BigDecimal("2.50"));

        assertEquals(FeeType.FIXED, rule.getFeeType());
        assertEquals(1L, rule.getServiceId());
        assertEquals(new BigDecimal("2.50"), rule.getFixedAmount());
        assertTrue(rule.isActive());
    }

    @Test
    void shouldCreatePercentageAndTieredRules() {

        FeeRule percentage = FeeRule.percentage(
                2L, new BigDecimal("1.5"), new BigDecimal("1.00"));

        FeeRule tiered = FeeRule.tiered(
                3L, new BigDecimal("200.00"), new BigDecimal("2.00"), new BigDecimal("4.00"));

        assertEquals(FeeType.PERCENTAGE, percentage.getFeeType());
        assertEquals(FeeType.TIERED, tiered.getFeeType());
    }

    @Test
    void shouldRejectMissingOrInvalidValues() {

        assertThrows(IllegalArgumentException.class,
                () -> FeeRule.fixed(null, new BigDecimal("2.50")));

        assertThrows(IllegalArgumentException.class,
                () -> FeeRule.fixed(1L, new BigDecimal("-1.00")));

        assertThrows(IllegalArgumentException.class,
                () -> FeeRule.percentage(1L, BigDecimal.ZERO, new BigDecimal("1.00")));

        assertThrows(IllegalArgumentException.class,
                () -> FeeRule.percentage(1L, new BigDecimal("101"), new BigDecimal("1.00")));

        assertThrows(IllegalArgumentException.class,
                () -> FeeRule.tiered(1L, null, new BigDecimal("2.00"), new BigDecimal("4.00")));
    }

    @Test
    void shouldDeactivateRule() {

        FeeRule rule = FeeRule.fixed(1L, new BigDecimal("2.50"));

        rule.deactivate();

        assertFalse(rule.isActive());
    }
}
