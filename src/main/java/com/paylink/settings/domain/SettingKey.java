package com.paylink.settings.domain;

/**
 * Every configurable setting in one place. The text keys must match the
 * rows inserted by migration V11__create_fee_rules_and_settings.sql.
 */
public enum SettingKey {

    PAYMENT_MIN_AMOUNT("payment.min_amount"),
    PAYMENT_MAX_AMOUNT("payment.max_amount"),
    DAILY_LIMIT_BASIC("limit.daily.basic"),
    DAILY_LIMIT_VERIFIED("limit.daily.verified"),
    VELOCITY_MAX_PAYMENTS("velocity.max_payments"),
    VELOCITY_WINDOW_SECONDS("velocity.window_seconds"),
    VELOCITY_SUSPENSION_MINUTES("velocity.suspension_minutes"),
    AGENT_COMMISSION_RATE("commission.agent_rate");

    private final String key;

    SettingKey(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }

    /** The SettingKey for a text key, for example "limit.daily.basic". */
    public static SettingKey fromKey(String key) {

        for (SettingKey settingKey : values()) {
            if (settingKey.key.equals(key)) {
                return settingKey;
            }
        }

        throw new IllegalArgumentException("Unknown setting: " + key);
    }
}
