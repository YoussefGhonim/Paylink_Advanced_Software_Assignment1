package com.paylink.reconciliation.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** One row of the reconciliation report (ERD RECONCILIATION_ITEMS). */
@Entity
@Table(name = "reconciliation_items")
public class ReconciliationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "settlement_file_id", nullable = false, updatable = false)
    private Long settlementFileId;

    /** Empty when the biller lists a payment PayLink does not have. */
    @Column(name = "payment_id", updatable = false)
    private Long paymentId;

    @Column(name = "biller_reference", length = 100, updatable = false)
    private String billerReference;

    @Column(name = "biller_amount", precision = 19, scale = 2, updatable = false)
    private BigDecimal billerAmount;

    @Column(name = "biller_status", length = 30, updatable = false)
    private String billerStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private ReconciliationResult result;

    @Column(columnDefinition = "TEXT")
    private String notes;

    protected ReconciliationItem() {
        // for JPA
    }

    public ReconciliationItem(Long settlementFileId, Long paymentId, SettlementLine line,
                              ReconciliationResult result, String notes) {
        this.settlementFileId = settlementFileId;
        this.paymentId = paymentId;
        if (line != null) {
            this.billerReference = line.reference();
            this.billerAmount = line.amount();
            this.billerStatus = line.status();
        }
        this.result = result;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Long getSettlementFileId() {
        return settlementFileId;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public String getBillerReference() {
        return billerReference;
    }

    public BigDecimal getBillerAmount() {
        return billerAmount;
    }

    public String getBillerStatus() {
        return billerStatus;
    }

    public ReconciliationResult getResult() {
        return result;
    }

    public String getNotes() {
        return notes;
    }
}
