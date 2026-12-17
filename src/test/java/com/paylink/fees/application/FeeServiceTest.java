package com.paylink.fees.application;

import com.paylink.fees.domain.FeePromotion;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FeeServiceTest {

    private static final Long ELECTRICITY_SERVICE = 1L;
    private static final LocalDate DECEMBER_15 = LocalDate.of(2026, 12, 15);

    private FeeRuleRepository feeRuleRepository;
    private FeePromotionRepository promotionRepository;
    private FeeService feeService;

    @BeforeEach
    void setUp() {

        feeRuleRepository = mock(FeeRuleRepository.class);
        promotionRepository = mock(FeePromotionRepository.class);

        feeService = new FeeService(feeRuleRepository, promotionRepository);
    }

    @Test
    void shouldUseActiveFeeRuleOfTheService() {

        when(feeRuleRepository.findByServiceIdAndActiveTrue(ELECTRICITY_SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(ELECTRICITY_SERVICE, new BigDecimal("2.50"))));

        BigDecimal fee = feeService.quoteFee(
                ELECTRICITY_SERVICE, "ELECTROCO", new BigDecimal("350.00"), DECEMBER_15);

        assertEquals(new BigDecimal("2.50"), fee);
    }

    @Test
    void shouldApplyActivePromotionOfTheBiller() {

        when(feeRuleRepository.findByServiceIdAndActiveTrue(ELECTRICITY_SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(ELECTRICITY_SERVICE, new BigDecimal("2.50"))));

        when(promotionRepository.findByBillerCodeAndActiveTrue("ELECTROCO"))
                .thenReturn(List.of(new FeePromotion(
                        "ELECTROCO",
                        LocalDate.of(2026, 12, 1),
                        LocalDate.of(2026, 12, 31),
                        new BigDecimal("0.00"))));

        BigDecimal fee = feeService.quoteFee(
                ELECTRICITY_SERVICE, "ELECTROCO", new BigDecimal("350.00"), DECEMBER_15);

        assertEquals(new BigDecimal("0.00"), fee);
    }

    @Test
    void shouldUseNewFeeAsSoonAsRuleChanges() {

        when(feeRuleRepository.findByServiceIdAndActiveTrue(ELECTRICITY_SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(ELECTRICITY_SERVICE, new BigDecimal("2.50"))));

        assertEquals(new BigDecimal("2.50"), feeService.quoteFee(
                ELECTRICITY_SERVICE, "ELECTROCO", new BigDecimal("350.00"), DECEMBER_15));

        // An admin saves a new rule (FR-24): no restart, the next quote uses it
        when(feeRuleRepository.findByServiceIdAndActiveTrue(ELECTRICITY_SERVICE))
                .thenReturn(Optional.of(FeeRule.fixed(ELECTRICITY_SERVICE, new BigDecimal("3.00"))));

        assertEquals(new BigDecimal("3.00"), feeService.quoteFee(
                ELECTRICITY_SERVICE, "ELECTROCO", new BigDecimal("350.00"), DECEMBER_15));
    }

    @Test
    void shouldFailClearlyWhenServiceHasNoFeeRule() {

        assertThrows(FeeRuleNotFoundException.class,
                () -> feeService.quoteFee(
                        99L, "ELECTROCO", new BigDecimal("350.00"), DECEMBER_15));
    }
}
