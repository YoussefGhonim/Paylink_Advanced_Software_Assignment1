package com.paylink.payments.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.fees.application.FeeAdminService;
import com.paylink.fees.application.FeeService;
import com.paylink.fees.domain.FeePromotion;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fraud.domain.FraudLimits;
import com.paylink.settings.application.SettingsService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs against a real PostgreSQL database (integration profile).
 * Checks migration V11 and the fee, promotion and setting entities.
 * Every test is rolled back afterwards (@Transactional).
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class FeeSettingsPersistenceIT {

    private static final Long SERVICE = 9002L;

    @Autowired
    private SettingsService settingsService;

    @Autowired
    private FeeAdminService feeAdminService;

    @Autowired
    private FeeService feeService;

    @Autowired
    private FeePromotionRepository promotionRepository;

    @Autowired
    private AccountService accountService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void shouldReadLimitsSeededByMigration() {

        FraudLimits limits = settingsService.fraudLimits();

        assertEquals(0, new BigDecimal("5.00").compareTo(limits.minPayment()));
        assertEquals(0, new BigDecimal("10000.00").compareTo(limits.maxPayment()));
        assertEquals(0, new BigDecimal("5000.00").compareTo(limits.basicDailyLimit()));
        assertEquals(0, new BigDecimal("30000.00").compareTo(limits.verifiedDailyLimit()));
        assertEquals(5, limits.maxPaymentsPerWindow());
        assertEquals(60, limits.windowSeconds());
        assertEquals(10, limits.suspensionMinutes());
        assertEquals(0, new BigDecimal("0.40").compareTo(settingsService.agentCommissionRate()));
    }

    @Test
    void shouldKeepOldFeeRuleAsHistoryWhenReplaced() {

        feeAdminService.replaceFeeRule(FeeRule.fixed(SERVICE, new BigDecimal("2.50")));
        flushAndClear();

        // the database allows only one active rule per service: this must not fail
        feeAdminService.replaceFeeRule(FeeRule.fixed(SERVICE, new BigDecimal("3.00")));
        flushAndClear();

        assertEquals(0, new BigDecimal("3.00")
                .compareTo(feeAdminService.activeRule(SERVICE).getFixedAmount()));

        Long allRules = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fee_rules WHERE service_id = ?", Long.class, SERVICE);
        Long activeRules = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM fee_rules WHERE service_id = ? AND active", Long.class, SERVICE);

        assertEquals(2L, allRules);
        assertEquals(1L, activeRules);
    }

    @Test
    void shouldApplyPromotionSavedInDatabase() {

        LocalDate today = LocalDate.now();

        feeAdminService.replaceFeeRule(FeeRule.fixed(SERVICE, new BigDecimal("2.50")));
        promotionRepository.save(new FeePromotion(
                "PROMO-IT", today.minusDays(1), today.plusDays(1), new BigDecimal("0.00")));
        flushAndClear();

        BigDecimal fee = feeService.quoteFee(SERVICE, "PROMO-IT", new BigDecimal("350.00"), today);

        assertEquals(0, BigDecimal.ZERO.compareTo(fee));
    }

    @Test
    void shouldSaveSettingChangeAndUseItNext() {

        // any real user row works as the "admin" for the updated_by column
        UserAccount admin = accountService.registerCustomer(
                "Settings Integration Admin",
                "01098888811",
                "30301011288811",
                "TestPass123"
        );

        settingsService.updateSetting("limit.daily.basic", "6000.00", admin.getId());
        flushAndClear();

        assertEquals(0, new BigDecimal("6000.00")
                .compareTo(settingsService.fraudLimits().basicDailyLimit()));

        Long updatedBy = jdbcTemplate.queryForObject(
                "SELECT updated_by FROM system_settings WHERE setting_key = 'limit.daily.basic'",
                Long.class);

        assertEquals(admin.getId(), updatedBy);
    }
}
