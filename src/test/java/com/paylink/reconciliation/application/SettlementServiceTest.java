package com.paylink.reconciliation.application;

import com.paylink.audit.application.AuditService;
import com.paylink.reconciliation.domain.SettlementFile;
import com.paylink.reconciliation.infrastructure.SettlementFileRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SettlementServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 13);

    private final SettlementFileRepository files = mock(SettlementFileRepository.class);
    private final SettlementPayments payments = mock(SettlementPayments.class);
    private final AuditService audit = mock(AuditService.class);
    private final List<SettlementFileEvent> published = new ArrayList<>();
    private SettlementService service;

    @BeforeEach
    void setUp() {
        when(payments.billerIdOf("ELECTROCO")).thenReturn(Optional.of(1L));
        when(payments.billerIdOf("NOPE")).thenReturn(Optional.empty());
        when(files.save(any(SettlementFile.class))).thenAnswer(call -> call.getArgument(0));
        service = new SettlementService(files, payments, published::add, audit);
    }

    @Test
    void uploadSavesTheFileAuditsItAndStartsReconciliation() {
        SettlementFileView view = service.receive(55L, "ELECTROCO", DAY, true, "electroco-13.csv",
                "reference,amount,status\nPL-1,350.00,PAID\nPL-2,10.00,PAID");

        assertEquals("electroco-13.csv", view.fileName());
        assertTrue(view.complete());
        assertEquals(1, published.size());
        assertEquals(2, published.get(0).lines().size());
        assertEquals(1L, published.get(0).billerId());
        verify(audit).recordAction(eq(55L), eq("UPLOAD_SETTLEMENT_FILE"), eq("SETTLEMENT_FILE"), any(),
                anyString(), isNull(),
                eq("{\"biller\":\"ELECTROCO\",\"date\":\"2026-12-13\",\"complete\":true,\"lines\":2}"));
    }

    @Test
    void aFileWithoutNameGetsOne() {
        SettlementFileView view = service.receive(55L, "ELECTROCO", DAY, false, " ", "PL-1,1.00,PAID");

        assertEquals("ELECTROCO-2026-12-13.csv", view.fileName());
        assertFalse(view.complete());
    }

    @Test
    void unknownBillerIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> service.receive(55L, "NOPE", DAY, true, null, "PL-1,1.00,PAID"));
        assertTrue(published.isEmpty());
    }

    @Test
    void aBrokenFileIsRejectedBeforeAnythingIsSaved() {
        assertThrows(IllegalArgumentException.class,
                () -> service.receive(55L, "ELECTROCO", DAY, true, null, "PL-1,abc,PAID"));
        assertTrue(published.isEmpty());
    }
}
