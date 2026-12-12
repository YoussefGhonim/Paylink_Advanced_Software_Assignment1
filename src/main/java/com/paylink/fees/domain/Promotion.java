package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A period in which one biller has a special fee (usually zero).
 * Start and end dates are both included.
 */
public class Promotion {

    private final String billerCode;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final BigDecimal feeOverride;

    public Promotion(
            String billerCode,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal feeOverride) {

        if (billerCode == null || billerCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Biller code is required");
        }

        if (startDate == null || endDate == null
                || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "Promotion must end on or after its start date");
        }

        this.billerCode = billerCode;
        this.startDate = startDate;
        this.endDate = endDate;
        this.feeOverride = MoneyRules.requireNonNegativeFee(feeOverride, "Promotion fee");
    }

    public boolean appliesTo(String billerCode, LocalDate date) {

        return this.billerCode.equals(billerCode)
                && !date.isBefore(startDate)
                && !date.isAfter(endDate);
    }

    public BigDecimal getFeeOverride() {
        return feeOverride;
    }
}
