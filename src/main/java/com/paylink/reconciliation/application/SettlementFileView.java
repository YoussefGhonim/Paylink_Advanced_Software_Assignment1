package com.paylink.reconciliation.application;

import com.paylink.reconciliation.domain.SettlementFile;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A settlement file as shown to support. */
public record SettlementFileView(Long id, Long billerId, String fileName, LocalDate settlementDate,
                                 boolean complete, LocalDateTime uploadedAt) {

    public static SettlementFileView from(SettlementFile file) {
        return new SettlementFileView(file.getId(), file.getBillerId(), file.getFileName(),
                file.getSettlementDate(), file.isComplete(), file.getUploadedAt());
    }
}
