package com.paylink.reconciliation.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads a settlement file in CSV form, one payment per line: reference,amount,status
 * (for example "PL-AB12,350.00,PAID"). A header line starting with "reference" is skipped.
 */
public final class SettlementCsv {

    private SettlementCsv() {
    }

    public static List<SettlementLine> parse(String csv) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
