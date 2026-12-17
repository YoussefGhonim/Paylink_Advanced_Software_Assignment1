package com.paylink.settings.application;

import com.paylink.settings.domain.SystemSetting;
import com.paylink.settings.infrastructure.SystemSettingRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SettingsUpdateTest {

    private static final Long ADMIN = 3L;

    private SystemSettingRepository repository;
    private SettingsService settingsService;
    private SystemSetting basicLimit;

    @BeforeEach
    void setUp() {

        repository = mock(SystemSettingRepository.class);
        settingsService = new SettingsService(repository);

        basicLimit = new SystemSetting("limit.daily.basic", "5000.00", "basic");

        List<SystemSetting> settings = new ArrayList<>();
        settings.add(new SystemSetting("payment.min_amount", "5.00", "min"));
        settings.add(new SystemSetting("payment.max_amount", "10000.00", "max"));
        settings.add(basicLimit);
        settings.add(new SystemSetting("limit.daily.verified", "30000.00", "verified"));
        settings.add(new SystemSetting("velocity.max_payments", "5", "count"));
        settings.add(new SystemSetting("velocity.window_seconds", "60", "window"));
        settings.add(new SystemSetting("velocity.suspension_minutes", "10", "suspension"));
        settings.add(new SystemSetting("commission.agent_rate", "0.40", "rate"));

        when(repository.findAll()).thenReturn(settings);
        when(repository.findById("limit.daily.basic")).thenReturn(Optional.of(basicLimit));
        when(repository.save(any(SystemSetting.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldChangeSettingAndRecordWhoChangedIt() {

        SystemSetting saved = settingsService.updateSetting("limit.daily.basic", "6000.00", ADMIN);

        assertEquals("6000.00", saved.getValue());
        assertEquals(ADMIN, saved.getUpdatedBy());
    }

    @Test
    void shouldRefuseUnknownSetting() {

        assertThrows(IllegalArgumentException.class,
                () -> settingsService.updateSetting("limit.daily.everyone", "1.00", ADMIN));
    }

    @Test
    void shouldRefuseValueThatIsNotANumber() {

        assertThrows(IllegalArgumentException.class,
                () -> settingsService.updateSetting("limit.daily.basic", "lots", ADMIN));
    }

    @Test
    void shouldRefuseLimitsThatMakeNoSense() {

        // basic daily limit above the verified one (30,000)
        assertThrows(IllegalArgumentException.class,
                () -> settingsService.updateSetting("limit.daily.basic", "40000.00", ADMIN));

        assertEquals("5000.00", basicLimit.getValue());
    }
}
