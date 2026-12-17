package com.paylink.settings.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * One configurable value, for example limit.daily.basic = 5000.00
 * (table system_settings, FR-24).
 */
@Entity
@Table(name = "system_settings")
public class SystemSetting {

    @Id
    @Column(name = "setting_key", length = 60)
    private String key;

    @Column(name = "setting_value", nullable = false, length = 100)
    private String value;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected SystemSetting() {
    }

    public SystemSetting(String key, String value, String description) {

        if (key == null || key.isBlank() || value == null || value.isBlank()) {
            throw new IllegalArgumentException("Setting key and value are required");
        }

        this.key = key;
        this.value = value;
        this.description = description;
        this.updatedAt = LocalDateTime.now();
    }

    /** Used by the admin endpoint later: records who changed the value. */
    public void changeValue(String newValue, Long adminId) {

        if (newValue == null || newValue.isBlank()) {
            throw new IllegalArgumentException("Setting value is required");
        }

        this.value = newValue;
        this.updatedBy = adminId;
        this.updatedAt = LocalDateTime.now();
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public String getDescription() {
        return description;
    }

    public Long getUpdatedBy() {
        return updatedBy;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
