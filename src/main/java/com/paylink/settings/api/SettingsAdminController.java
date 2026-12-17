package com.paylink.settings.api;

import com.paylink.payments.api.CurrentUserProvider;
import com.paylink.settings.application.SettingsService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Admin endpoints for limits and rates (FR-24). The next payment uses a
 * changed value, without a restart. Only ADMIN users reach them.
 */
@RestController
@RequestMapping("/api/admin/settings")
public class SettingsAdminController {

    private final SettingsService settingsService;
    private final CurrentUserProvider currentUserProvider;

    public SettingsAdminController(
            SettingsService settingsService,
            CurrentUserProvider currentUserProvider) {

        this.settingsService = settingsService;
        this.currentUserProvider = currentUserProvider;
    }

    /** GET /api/admin/settings: all limits and rates. */
    @GetMapping
    public List<SettingResponse> all() {
        return settingsService.allSettings().stream()
                .map(SettingResponse::from)
                .toList();
    }

    /** PUT /api/admin/settings/{key}: change one value, for example limit.daily.basic. */
    @PutMapping("/{key}")
    public SettingResponse update(
            @PathVariable("key") String key,
            @Valid @RequestBody SettingUpdateRequest request,
            Authentication authentication) {

        Long adminId = currentUserProvider.current(authentication).userId();

        return SettingResponse.from(settingsService.updateSetting(key, request.value(), adminId));
    }
}
