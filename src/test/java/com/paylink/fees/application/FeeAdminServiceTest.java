package com.paylink.fees.application;

import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeeAdminServiceTest {

    private FeeRuleRepository feeRuleRepository;
    private FeeAdminService feeAdminService;

    @BeforeEach
    void setUp() {

        feeRuleRepository = mock(FeeRuleRepository.class);
        feeAdminService = new FeeAdminService(feeRuleRepository, mock(FeePromotionRepository.class));

        when(feeRuleRepository.save(any(FeeRule.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldDeactivateOldRuleAndKeepItAsHistory() {

        FeeRule oldRule = FeeRule.fixed(1L, new BigDecimal("2.50"));
        when(feeRuleRepository.findByServiceIdAndActiveTrue(1L)).thenReturn(Optional.of(oldRule));

        FeeRule newRule = FeeRule.fixed(1L, new BigDecimal("3.00"));
        feeAdminService.replaceFeeRule(newRule);

        assertFalse(oldRule.isActive());
        assertTrue(newRule.isActive());

        // the old rule is saved (not deleted) before the new one
        verify(feeRuleRepository).saveAndFlush(oldRule);
        verify(feeRuleRepository).save(newRule);
    }

    @Test
    void shouldJustSaveWhenServiceHasNoRuleYet() {

        FeeRule firstRule = FeeRule.fixed(2L, new BigDecimal("2.50"));

        feeAdminService.replaceFeeRule(firstRule);

        verify(feeRuleRepository, never()).saveAndFlush(any(FeeRule.class));
        verify(feeRuleRepository).save(firstRule);
    }

    @Test
    void shouldFailClearlyWhenServiceHasNoActiveRule() {

        assertThrows(FeeRuleNotFoundException.class, () -> feeAdminService.activeRule(99L));
    }
}
