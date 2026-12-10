package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class FeePolicy {

    public BigDecimal calculateFee(
            FeeStrategy strategy,
            BigDecimal amount,
            String billerCode,
            LocalDate date,
            List<Promotion> promotions) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
