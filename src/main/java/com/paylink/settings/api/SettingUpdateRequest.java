package com.paylink.settings.api;

import jakarta.validation.constraints.NotBlank;

public record SettingUpdateRequest(@NotBlank String value) {
}
