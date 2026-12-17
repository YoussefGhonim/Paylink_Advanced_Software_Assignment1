package com.paylink.settings.application;

import com.paylink.fraud.domain.FraudLimits;
import com.paylink.settings.domain.SystemSetting;
import com.paylink.settings.infrastructure.SystemSettingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettingsServiceTest {

    private SystemSettingRepository repository;
    private SettingsService settingsService;

    // The same starting values as migration V11
    private List<SystemSetting> briefSettings() {
        List<SystemSetting> settings = new ArrayList<>();
        settings.add(new SystemSetting("payment.min_amount", "5.00", "min"));
        settings.add(new SystemSetting("payment.max_amount", "10000.00", "max"));
        settings.add(new SystemSetting("limit.daily.basic", "5000.00", "basic"));
        settings.add(new SystemSetting("limit.daily.verified", "30000.00", "verified"));
        settings.add(new SystemSetting("velocity.max_payments", "5", "count"));
        settings.add(new SystemSetting("velocity.window_seconds", "60", "window"));
        settings.add(new SystemSetting("velocity.suspension_minutes", "10", "suspension"));
        settings.add(new SystemSetting("commission.agent_rate", "0.40", "rate"));
        return settings;
    }

    @BeforeEach
    void setUp() {
        repository = mock(SystemSettingRepository.class);
        settingsService = new SettingsService(repository);
    }

    @Test
    void shouldBuildFraudLimitsFromSettings() {

        when(repository.findAll()).thenReturn(briefSettings());

        FraudLimits limits = settingsService.fraudLimits();

        assertEquals(new BigDecimal("5.00"), limits.minPayment());
        assertEquals(new BigDecimal("10000.00"), limits.maxPayment());
        assertEquals(new BigDecimal("5000.00"), limits.basicDailyLimit());
        assertEquals(new BigDecimal("30000.00"), limits.verifiedDailyLimit());
        assertEquals(5, limits.maxPaymentsPerWindow());
        assertEquals(60, limits.windowSeconds());
        assertEquals(10, limits.suspensionMinutes());
    }

    @Test
    void shouldReadAgentCommissionRate() {

        when(repository.findAll()).thenReturn(briefSettings());

        assertEquals(new BigDecimal("0.40"), settingsService.agentCommissionRate());
    }

    @Test
    void shouldUseChangedSettingWithoutRestart() {

        List<SystemSetting> changed = briefSettings();
        changed.set(2, new SystemSetting("limit.daily.basic", "6000.00", "basic"));

        when(repository.findAll()).thenReturn(changed);

        assertEquals(new BigDecimal("6000.00"),
                settingsService.fraudLimits().basicDailyLimit());
    }

    @Test
    void shouldFailClearlyWhenSettingIsMissing() {

        List<SystemSetting> missing = briefSettings();
        missing.remove(0);

        when(repository.findAll()).thenReturn(missing);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> settingsService.fraudLimits());

        assertEquals("Missing setting: payment.min_amount", error.getMessage());
    }

    @Test
    void shouldFailClearlyWhenSettingIsNotANumber() {

        List<SystemSetting> broken = briefSettings();
        broken.set(4, new SystemSetting("velocity.max_payments", "five", "count"));

        when(repository.findAll()).thenReturn(broken);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> settingsService.fraudLimits());

        assertEquals("Setting velocity.max_payments is not a valid number: five",
                error.getMessage());
    }
}
