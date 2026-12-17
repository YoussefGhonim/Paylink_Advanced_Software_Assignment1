package com.paylink.reconciliation.application;

import com.paylink.audit.application.AuditService;
import com.paylink.billers.application.PaymentUpdates;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.reconciliation.domain.PaymentRecord;
import com.paylink.reconciliation.domain.ReconciliationItem;
import com.paylink.reconciliation.domain.ReconciliationResult;
import com.paylink.reconciliation.domain.SettlementFile;
import com.paylink.reconciliation.domain.SettlementLine;
import com.paylink.reconciliation.infrastructure.ReconciliationItemRepository;
import com.paylink.reconciliation.infrastructure.SettlementFileRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReconciliationServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 13);
    private static final Long FILE_ID = 7L;
    private static final Long BILLER_ID = 1L;

    private final List<ReconciliationItem> saved = new ArrayList<>();
    private final SettlementFileRepository files = mock(SettlementFileRepository.class);
    private final ReconciliationItemRepository items = mock(ReconciliationItemRepository.class);
    private final SettlementPayments payments = mock(SettlementPayments.class);
    private final PaymentUpdates updates = mock(PaymentUpdates.class);
    private final AuditService audit = mock(AuditService.class);
    private ReconciliationService service;

    @BeforeEach
    void setUp() {
        when(items.save(any(ReconciliationItem.class))).thenAnswer(call -> {
            saved.add(call.getArgument(0));
            return call.getArgument(0);
        });
        when(payments.findByReference(anyString())).thenReturn(Optional.empty());
        when(payments.sentToBiller(BILLER_ID, DAY)).thenReturn(List.of());
        service = new ReconciliationService(files, items, payments, updates, audit);
    }

    private PaymentRecord payment(long id, String reference, PaymentStatus status) {
        PaymentRecord record = new PaymentRecord(id, reference, status, new BigDecimal("350.00"));
        when(payments.findByReference(reference)).thenReturn(Optional.of(record));
        return record;
    }

    private SettlementLine paid(String reference) {
        return new SettlementLine(reference, new BigDecimal("350.00"), "PAID");
    }

    private SettlementFileEvent event(boolean complete, SettlementLine... lines) {
        return new SettlementFileEvent(FILE_ID, BILLER_ID, DAY, complete, List.of(lines));
    }

    @Test
    void hardCase7_failedPaymentListedAsPaidIsFlaggedAndThePaymentIsNotTouched() {
        payment(10L, "PL-F", PaymentStatus.FAILED);

        List<ReconciliationItem> report = service.reconcile(event(true, paid("PL-F")));

        assertEquals(1, report.size());
        assertEquals(ReconciliationResult.MISMATCH, report.get(0).getResult());
        assertEquals(10L, report.get(0).getPaymentId());
        assertTrue(report.get(0).getNotes().contains("Support must review"));
        verify(updates, never()).billerAnswered(anyString(), any(BillerResult.class));
    }

    @Test
    void unknownPaymentListedAsPaidIsCompletedThroughPaymentUpdatesAndAudited() {
        payment(11L, "PL-U", PaymentStatus.UNKNOWN);

        service.reconcile(event(true, paid("PL-U")));

        verify(updates).billerAnswered("PL-U", BillerResult.success("SETTLEMENT-7"));
        verify(audit).recordAction(isNull(), eq("RECONCILIATION_SETTLED_PAYMENT"), eq("PAYMENT"), eq(11L),
                anyString(), eq("{\"status\":\"UNKNOWN\"}"), eq("{\"status\":\"COMPLETED\"}"));
        assertEquals(ReconciliationResult.MATCHED, saved.get(0).getResult());
    }

    @Test
    void unknownPaymentMissingFromACompleteFileIsFailedAndRefunded() {
        PaymentRecord unknown = new PaymentRecord(12L, "PL-GONE", PaymentStatus.UNKNOWN, BigDecimal.TEN);
        when(payments.sentToBiller(BILLER_ID, DAY)).thenReturn(List.of(unknown));

        service.reconcile(event(true));

        verify(updates).billerAnswered(eq("PL-GONE"), any(BillerResult.class));
        assertEquals(ReconciliationResult.MISSING_IN_SETTLEMENT, saved.get(0).getResult());
    }

    @Test
    void unknownPaymentMissingFromAnIncompleteFileIsLeftAlone() {
        PaymentRecord unknown = new PaymentRecord(12L, "PL-GONE", PaymentStatus.UNKNOWN, BigDecimal.TEN);
        when(payments.sentToBiller(BILLER_ID, DAY)).thenReturn(List.of(unknown));

        service.reconcile(event(false));

        verify(updates, never()).billerAnswered(anyString(), any(BillerResult.class));
        assertTrue(saved.get(0).getNotes().contains("incomplete"));
    }

    @Test
    void everyLineAndEveryMissingPaymentGetsOneRow() {
        payment(13L, "PL-OK", PaymentStatus.COMPLETED);
        PaymentRecord okAgain = new PaymentRecord(13L, "PL-OK", PaymentStatus.COMPLETED, new BigDecimal("350.00"));
        PaymentRecord notListed = new PaymentRecord(14L, "PL-NOT", PaymentStatus.COMPLETED, BigDecimal.ONE);
        when(payments.sentToBiller(BILLER_ID, DAY)).thenReturn(List.of(okAgain, notListed));

        List<ReconciliationItem> report = service.reconcile(event(true, paid("PL-OK"), paid("PL-NEW")));

        assertEquals(3, report.size());
        assertEquals(ReconciliationResult.MATCHED, report.get(0).getResult());
        assertEquals(ReconciliationResult.MISSING_IN_PAYLINK, report.get(1).getResult());
        assertEquals(ReconciliationResult.MISSING_IN_SETTLEMENT, report.get(2).getResult());
        assertEquals(14L, report.get(2).getPaymentId());
    }

    @Test
    void aFailedUpdateIsWrittenInTheNotesForSupport() {
        payment(15L, "PL-U2", PaymentStatus.UNKNOWN);
        doThrow(new IllegalStateException("database is down"))
                .when(updates).billerAnswered(anyString(), any(BillerResult.class));

        service.reconcile(event(true, paid("PL-U2")));

        assertTrue(saved.get(0).getNotes().contains("the update failed: database is down"));
        verify(audit, never()).recordAction(any(), anyString(), anyString(), anyLong(), anyString(), anyString(),
                anyString());
    }

    @Test
    void theSameFileTwiceIsReconciledOnlyOnce() {
        when(items.existsBySettlementFileId(FILE_ID)).thenReturn(true);

        List<ReconciliationItem> report = service.reconcile(event(true, paid("PL-X")));

        assertTrue(report.isEmpty());
        verify(items, never()).save(any(ReconciliationItem.class));
    }

    @Test
    void reportCountsEveryResult() {
        SettlementFile file = new SettlementFile(BILLER_ID, "electroco.csv", DAY, true);
        when(files.findById(FILE_ID)).thenReturn(Optional.of(file));
        when(items.findBySettlementFileIdOrderByIdAsc(FILE_ID)).thenReturn(List.of(
                new ReconciliationItem(FILE_ID, 1L, null, ReconciliationResult.MATCHED, "ok"),
                new ReconciliationItem(FILE_ID, 2L, null, ReconciliationResult.MISMATCH, "x. Support must review."),
                new ReconciliationItem(FILE_ID, 3L, null, ReconciliationResult.MATCHED, "ok")));

        ReconciliationReport report = service.report(FILE_ID);

        assertEquals(Map.of(ReconciliationResult.MATCHED, 2L, ReconciliationResult.MISMATCH, 1L,
                ReconciliationResult.MISSING_IN_PAYLINK, 0L, ReconciliationResult.MISSING_IN_SETTLEMENT, 0L),
                report.totals());
        assertEquals(1, report.needsReview());
        assertEquals(3, report.items().size());
        assertEquals("electroco.csv", report.file().fileName());
    }

    @Test
    void reportOfAnUnknownFileFails() {
        when(files.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.report(99L));
    }

    @Test
    void listsTheFilesOfADay() {
        when(files.findBySettlementDateOrderByIdAsc(DAY)).thenReturn(
                List.of(new SettlementFile(BILLER_ID, "a.csv", DAY, true)));

        assertEquals("a.csv", service.filesOf(DAY).get(0).fileName());
    }
}
