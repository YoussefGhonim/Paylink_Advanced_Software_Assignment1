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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public ReconciliationReport report(Long fileId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<SettlementFileView> filesOf(LocalDate day) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
