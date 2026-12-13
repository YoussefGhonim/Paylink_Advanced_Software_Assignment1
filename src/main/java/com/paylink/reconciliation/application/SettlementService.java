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
        Long billerId = payments.billerIdOf(billerCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown biller " + billerCode));
        List<SettlementLine> lines = SettlementCsv.parse(csv);
        String name = fileName == null || fileName.isBlank() ? billerCode + "-" + day + ".csv" : fileName;

        SettlementFile file = files.save(new SettlementFile(billerId, name, day, complete));
        auditService.recordAction(userId, "UPLOAD_SETTLEMENT_FILE", "SETTLEMENT_FILE", file.getId(),
                "Settlement file uploaded for reconciliation", null,
                "{\"biller\":\"" + billerCode + "\",\"date\":\"" + day + "\",\"complete\":" + complete
                        + ",\"lines\":" + lines.size() + "}");

        publisher.publish(new SettlementFileEvent(file.getId(), billerId, day, complete, lines));
        return SettlementFileView.from(file);
    }
}
