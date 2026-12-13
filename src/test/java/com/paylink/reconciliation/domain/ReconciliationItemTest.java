package com.paylink.reconciliation.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconciliationItemTest {

    @Test
    void keepsTheBillersLineAndTheResult() {
        SettlementLine line = new SettlementLine("PL-1", new BigDecimal("350.00"), "PAID");

        ReconciliationItem item = new ReconciliationItem(3L, 9L, line, ReconciliationResult.MISMATCH, "check");

        assertEquals(3L, item.getSettlementFileId());
        assertEquals(9L, item.getPaymentId());
        assertEquals("PL-1", item.getBillerReference());
        assertEquals(new BigDecimal("350.00"), item.getBillerAmount());
        assertEquals("PAID", item.getBillerStatus());
        assertEquals(ReconciliationResult.MISMATCH, item.getResult());
        assertEquals("check", item.getNotes());
    }

    @Test
    void aPaymentMissingFromTheFileHasNoBillerData() {
        ReconciliationItem item = new ReconciliationItem(3L, 9L, null,
                ReconciliationResult.MISSING_IN_SETTLEMENT, "missing");

        assertNull(item.getBillerReference());
        assertNull(item.getBillerAmount());
        assertNull(item.getBillerStatus());
    }

    @Test
    void settlementFileRemembersIfItIsComplete() {
        SettlementFile file = new SettlementFile(1L, "electroco.csv", LocalDate.of(2026, 12, 13), false);

        assertEquals(1L, file.getBillerId());
        assertEquals("electroco.csv", file.getFileName());
        assertEquals(LocalDate.of(2026, 12, 13), file.getSettlementDate());
        assertTrue(!file.isComplete());
        assertTrue(file.getUploadedAt() != null);
    }
}
