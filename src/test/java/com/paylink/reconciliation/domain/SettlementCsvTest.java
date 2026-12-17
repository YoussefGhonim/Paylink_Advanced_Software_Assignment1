package com.paylink.reconciliation.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettlementCsvTest {

    @Test
    void readsLinesAndSkipsTheHeaderAndEmptyLines() {
        List<SettlementLine> lines = SettlementCsv.parse(
                "reference,amount,status\nPL-1, 350.00 ,paid\n\nPL-2,120.50,REFUSED\n");

        assertEquals(2, lines.size());
        assertEquals(new SettlementLine("PL-1", new BigDecimal("350.00"), "PAID"), lines.get(0));
        assertTrue(lines.get(0).paid());
        assertFalse(lines.get(1).paid());
    }

    @Test
    void windowsLineEndingsWork() {
        assertEquals(2, SettlementCsv.parse("PL-1,1.00,PAID\r\nPL-2,2.00,PAID").size());
    }

    @Test
    void anEmptyFileHasNoLines() {
        assertTrue(SettlementCsv.parse("reference,amount,status\n").isEmpty());
    }

    @Test
    void aLineWithMissingColumnsIsRejectedWithItsNumber() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> SettlementCsv.parse("PL-1,1.00,PAID\nPL-2,2.00"));

        assertEquals("Line 2: expected reference,amount,status", error.getMessage());
    }

    @Test
    void aWrongAmountIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> SettlementCsv.parse("PL-1,ten,PAID"));

        assertEquals("Line 1: the amount is not a number", error.getMessage());
    }

    @Test
    void noFileIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> SettlementCsv.parse(null));
    }
}
