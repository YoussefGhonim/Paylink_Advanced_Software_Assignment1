package com.paylink.reconciliation.domain;

import java.math.BigDecimal;

/** One line of a settlement file: PayLink's payment reference, the amount the biller got, and its status. */
public record SettlementLine(String reference, BigDecimal amount, String status) {

    public static final String PAID = "PAID";

    public boolean paid() {
        return PAID.equalsIgnoreCase(status);
    }
}
