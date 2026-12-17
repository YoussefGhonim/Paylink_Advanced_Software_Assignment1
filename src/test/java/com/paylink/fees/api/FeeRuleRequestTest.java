package com.paylink.fees.api;

import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.domain.FeeType;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FeeRuleRequestTest {

    @Test
    void shouldBuildEachFeeType() {

        FeeRule fixed = new FeeRuleRequest(1L, FeeType.FIXED, new BigDecimal("2.50"),
                null, null, null, null, null).toFeeRule();

        FeeRule percentage = new FeeRuleRequest(2L, FeeType.PERCENTAGE, null,
                new BigDecimal("1.5"), new BigDecimal("1.00"), null, null, null).toFeeRule();

        FeeRule tiered = new FeeRuleRequest(3L, FeeType.TIERED, null, null, null,
                new BigDecimal("200.00"), new BigDecimal("2.00"), new BigDecimal("4.00")).toFeeRule();

        assertEquals(FeeType.FIXED, fixed.getFeeType());
        assertEquals(FeeType.PERCENTAGE, percentage.getFeeType());
        assertEquals(FeeType.TIERED, tiered.getFeeType());
    }

    @Test
    void shouldRefuseRuleWithoutTheNumbersItNeeds() {

        // FIXED without fixedAmount
        assertThrows(IllegalArgumentException.class, () -> new FeeRuleRequest(
                1L, FeeType.FIXED, null, null, null, null, null, null).toFeeRule());

        // no fee type at all
        assertThrows(IllegalArgumentException.class, () -> new FeeRuleRequest(
                1L, null, new BigDecimal("2.50"), null, null, null, null, null).toFeeRule());
    }
}
