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
        if (csv == null) {
            throw new IllegalArgumentException("The settlement file is empty");
        }
        List<SettlementLine> lines = new ArrayList<>();
        String[] rows = csv.split("\\R");
        for (int i = 0; i < rows.length; i++) {
            String row = rows[i].trim();
            if (row.isEmpty() || row.toLowerCase(Locale.ROOT).startsWith("reference")) {
                continue;
            }
            lines.add(parseRow(row, i + 1));
        }
        return lines;
    }

    private static SettlementLine parseRow(String row, int lineNumber) {
        String[] parts = row.split(",");
        if (parts.length != 3 || parts[0].isBlank()) {
            throw new IllegalArgumentException("Line " + lineNumber + ": expected reference,amount,status");
        }
        try {
            BigDecimal amount = new BigDecimal(parts[1].trim());
            return new SettlementLine(parts[0].trim(), amount, parts[2].trim().toUpperCase(Locale.ROOT));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Line " + lineNumber + ": the amount is not a number");
        }
    }
}
