package com.paylink.settings.application;

import com.paylink.fraud.domain.FraudLimits;
import com.paylink.settings.infrastructure.SystemSettingRepository;

import java.math.BigDecimal;

public class SettingsService {

    public SettingsService(SystemSettingRepository repository) {
        // not implemented yet (TDD red step)
    }

    public FraudLimits fraudLimits() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public BigDecimal agentCommissionRate() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
