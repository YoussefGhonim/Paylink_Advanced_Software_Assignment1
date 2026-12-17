package com.paylink.settings.api;

import com.paylink.settings.domain.SystemSetting;

import java.time.LocalDateTime;

public record SettingResponse(
        String key,
        String value,
        String description,
        Long updatedBy,
        LocalDateTime updatedAt) {

    public static SettingResponse from(SystemSetting setting) {
        return new SettingResponse(
                setting.getKey(),
                setting.getValue(),
                setting.getDescription(),
                setting.getUpdatedBy(),
                setting.getUpdatedAt());
    }
}
