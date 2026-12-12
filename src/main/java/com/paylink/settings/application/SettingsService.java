package com.paylink.settings.application;

import com.paylink.fraud.domain.FraudLimits;
import com.paylink.settings.domain.SettingKey;
import com.paylink.settings.domain.SystemSetting;
import com.paylink.settings.infrastructure.SystemSettingRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Reads limits and rates from system_settings on every call, so an admin's
 * change applies to the next payment without a restart (FR-24).
 */
@Service
public class SettingsService {

    private final SystemSettingRepository repository;

    public SettingsService(SystemSettingRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public FraudLimits fraudLimits() {

        Map<String, String> settings = loadAll();

        return new FraudLimits(
                decimal(settings, SettingKey.PAYMENT_MIN_AMOUNT),
                decimal(settings, SettingKey.PAYMENT_MAX_AMOUNT),
                decimal(settings, SettingKey.DAILY_LIMIT_BASIC),
                decimal(settings, SettingKey.DAILY_LIMIT_VERIFIED),
                integer(settings, SettingKey.VELOCITY_MAX_PAYMENTS),
                integer(settings, SettingKey.VELOCITY_WINDOW_SECONDS),
                integer(settings, SettingKey.VELOCITY_SUSPENSION_MINUTES));
    }

    @Transactional(readOnly = true)
    public BigDecimal agentCommissionRate() {
        return decimal(loadAll(), SettingKey.AGENT_COMMISSION_RATE);
    }

    private Map<String, String> loadAll() {

        Map<String, String> settings = new HashMap<>();

        for (SystemSetting setting : repository.findAll()) {
            settings.put(setting.getKey(), setting.getValue());
        }

        return settings;
    }

    private String require(Map<String, String> settings, SettingKey key) {

        String value = settings.get(key.key());

        if (value == null) {
            throw new IllegalStateException("Missing setting: " + key.key());
        }

        return value.trim();
    }

    private BigDecimal decimal(Map<String, String> settings, SettingKey key) {

        String value = require(settings, key);

        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Setting " + key.key() + " is not a valid number: " + value);
        }
    }

    private int integer(Map<String, String> settings, SettingKey key) {

        String value = require(settings, key);

        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Setting " + key.key() + " is not a valid number: " + value);
        }
    }
}
