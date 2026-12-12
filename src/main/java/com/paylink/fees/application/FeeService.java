package com.paylink.fees.application;

import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

public class FeeService {

    public FeeService(
            FeeRuleRepository feeRuleRepository,
            FeePromotionRepository promotionRepository) {
        // not implemented yet (TDD red step)
    }

    public BigDecimal quoteFee(
            Long serviceId,
            String billerCode,
            BigDecimal billAmount,
            LocalDate date) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
