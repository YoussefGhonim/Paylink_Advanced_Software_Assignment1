package com.paylink.reconciliation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** A biller's daily settlement file (ERD SETTLEMENT_FILES). */
@Entity
@Table(name = "settlement_files")
public class SettlementFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "biller_id", nullable = false, updatable = false)
    private Long billerId;

    @Column(name = "file_name", nullable = false, length = 200, updatable = false)
    private String fileName;

    @Column(name = "settlement_date", nullable = false, updatable = false)
    private LocalDate settlementDate;

    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;

    /** ERD note A-24: an incomplete file cannot prove that the biller did not receive a payment. */
    @Column(name = "is_complete", nullable = false, updatable = false)
    private boolean complete;

    protected SettlementFile() {
        // for JPA
    }

    public SettlementFile(Long billerId, String fileName, LocalDate settlementDate, boolean complete) {
        this.billerId = billerId;
        this.fileName = fileName;
        this.settlementDate = settlementDate;
        this.complete = complete;
        this.uploadedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getBillerId() {
        return billerId;
    }

    public String getFileName() {
        return fileName;
    }

    public LocalDate getSettlementDate() {
        return settlementDate;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public boolean isComplete() {
        return complete;
    }
}
