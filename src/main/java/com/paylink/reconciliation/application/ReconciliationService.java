package com.paylink.reconciliation.application;

import com.paylink.audit.application.AuditService;
import com.paylink.billers.application.PaymentUpdates;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.reconciliation.domain.Decision;
import com.paylink.reconciliation.domain.PaymentAction;
import com.paylink.reconciliation.domain.PaymentRecord;
import com.paylink.reconciliation.domain.ReconciliationItem;
import com.paylink.reconciliation.domain.ReconciliationResult;
import com.paylink.reconciliation.domain.ReconciliationRules;
import com.paylink.reconciliation.domain.SettlementFile;
import com.paylink.reconciliation.domain.SettlementLine;
import com.paylink.reconciliation.infrastructure.ReconciliationItemRepository;
import com.paylink.reconciliation.infrastructure.SettlementFileRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Compares a settlement file with PayLink's payments and stores one report row per payment (FR-26).
 * Unknown payments are settled through Member 3's PaymentUpdates (it opens its own transaction);
 * every other difference is only flagged for support (hard case 7).
 */
@Service
public class ReconciliationService {

    private static final Logger LOG = LoggerFactory.getLogger(ReconciliationService.class);

    private final SettlementFileRepository files;
    private final ReconciliationItemRepository items;
    private final SettlementPayments payments;
    private final PaymentUpdates paymentUpdates;
    private final AuditService auditService;

    public ReconciliationService(SettlementFileRepository files, ReconciliationItemRepository items,
                                 SettlementPayments payments, PaymentUpdates paymentUpdates,
                                 AuditService auditService) {
        this.files = files;
        this.items = items;
        this.payments = payments;
        this.paymentUpdates = paymentUpdates;
        this.auditService = auditService;
    }

    public List<ReconciliationItem> reconcile(SettlementFileEvent event) {
        if (items.existsBySettlementFileId(event.fileId())) {
            // the same event came twice: the file was already reconciled
            LOG.info("Settlement file {} was already reconciled, ignored", event.fileId());
            return List.of();
        }
        List<ReconciliationItem> report = new ArrayList<>();
        Set<String> inFile = new HashSet<>();

        for (SettlementLine line : event.lines()) {
            inFile.add(line.reference());
            PaymentRecord payment = payments.findByReference(line.reference()).orElse(null);
            report.add(handle(event, line, payment));
        }
        for (PaymentRecord payment : payments.sentToBiller(event.billerId(), event.settlementDate())) {
            if (!inFile.contains(payment.reference())) {
                report.add(handle(event, null, payment));
            }
        }
        return report;
    }

    private ReconciliationItem handle(SettlementFileEvent event, SettlementLine line, PaymentRecord payment) {
        Decision decision = ReconciliationRules.compare(line, payment, event.complete());
        String notes = decision.notes();
        if (decision.action() != PaymentAction.NONE) {
            notes = applyToUnknownPayment(event.fileId(), payment, decision);
        }
        Long paymentId = payment == null ? null : payment.id();
        return items.save(new ReconciliationItem(event.fileId(), paymentId, line, decision.result(), notes));
    }

    private String applyToUnknownPayment(Long fileId, PaymentRecord payment, Decision decision) {
        boolean confirm = decision.action() == PaymentAction.CONFIRM;
        try {
            paymentUpdates.billerAnswered(payment.reference(), confirm
                    ? BillerResult.success("SETTLEMENT-" + fileId)
                    : BillerResult.refused("Not received by the biller (settlement file " + fileId + ")"));
            auditService.recordAction(null, "RECONCILIATION_SETTLED_PAYMENT", "PAYMENT", payment.id(),
                    decision.notes(), "{\"status\":\"UNKNOWN\"}",
                    "{\"status\":\"" + (confirm ? "COMPLETED" : "FAILED") + "\"}");
            return decision.notes();
        } catch (RuntimeException e) {
            LOG.warn("Could not update payment {}: {}", payment.reference(), e.getMessage());
            return decision.notes() + " (the update failed: " + e.getMessage() + "). "
                    + ReconciliationRules.REVIEW_NOTE;
        }
    }

    public ReconciliationReport report(Long fileId) {
        SettlementFile file = files.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown settlement file " + fileId));
        List<ReconciliationItemView> rows = items.findBySettlementFileIdOrderByIdAsc(fileId).stream()
                .map(ReconciliationItemView::from).toList();

        return new ReconciliationReport(SettlementFileView.from(file), totalsOf(rows), needsReview(rows), rows);
    }

    /** How many rows have each result; results with no rows show 0. */
    private static Map<ReconciliationResult, Long> totalsOf(List<ReconciliationItemView> rows) {
        Map<ReconciliationResult, Long> totals = new EnumMap<>(ReconciliationResult.class);
        for (ReconciliationResult result : ReconciliationResult.values()) {
            totals.put(result, 0L);
        }
        rows.forEach(row -> totals.merge(row.result(), 1L, Long::sum));
        return totals;
    }

    private static long needsReview(List<ReconciliationItemView> rows) {
        return rows.stream()
                .filter(row -> row.notes() != null && row.notes().endsWith(ReconciliationRules.REVIEW_NOTE))
                .count();
    }

    public List<SettlementFileView> filesOf(LocalDate day) {
        return files.findBySettlementDateOrderByIdAsc(day).stream().map(SettlementFileView::from).toList();
    }
}
