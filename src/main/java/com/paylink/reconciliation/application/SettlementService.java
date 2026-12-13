package com.paylink.reconciliation.application;

import com.paylink.audit.application.AuditService;
import com.paylink.reconciliation.domain.SettlementCsv;
import com.paylink.reconciliation.domain.SettlementFile;
import com.paylink.reconciliation.domain.SettlementLine;
import com.paylink.reconciliation.infrastructure.SettlementFileRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Support or an admin uploads a biller's settlement file. The file is saved, the upload is audited,
 * and a "settlement file received" event starts the reconciliation (directly or through RabbitMQ).
 */
@Service
public class SettlementService {

    private final SettlementFileRepository files;
    private final SettlementPayments payments;
    private final SettlementEventPublisher publisher;
    private final AuditService auditService;

    public SettlementService(SettlementFileRepository files, SettlementPayments payments,
                             SettlementEventPublisher publisher, AuditService auditService) {
        this.files = files;
        this.payments = payments;
        this.publisher = publisher;
        this.auditService = auditService;
    }

    public SettlementFileView receive(Long userId, String billerCode, LocalDate day, boolean complete,
                                      String fileName, String csv) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
