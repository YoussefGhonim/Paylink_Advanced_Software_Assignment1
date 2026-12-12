package com.paylink.settings.infrastructure;

import com.paylink.settings.domain.SystemSetting;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, String> {
}
