package com.paylink.billers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * One callback a biller sent about a payment (table biller_callbacks,
 * FR-14). Never changed after it is saved: it is the record of what the
 * biller told us and when.
 */
@Entity
@Table(name = "biller_callbacks")
public class BillerCallback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false, updatable = false)
    private Long paymentId;

    @Column(name = "biller_reference", length = 100, updatable = false)
    private String billerReference;

    @Column(nullable = false, length = 10, updatable = false)
    private String result;

    @Column(name = "raw_payload", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(name = "is_duplicate", nullable = false, updatable = false)
    private boolean duplicate;

    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;

    protected BillerCallback() {
    }

    private BillerCallback(
            Long paymentId, String billerReference, String result, String rawPayload,
            boolean duplicate, LocalDateTime receivedAt) {

        if (paymentId == null || result == null || rawPayload == null || receivedAt == null) {
            throw new IllegalArgumentException("Payment, result, payload and time are required");
        }

        this.paymentId = paymentId;
        this.billerReference = billerReference;
        this.result = result;
        this.rawPayload = rawPayload;
        this.duplicate = duplicate;
        this.receivedAt = receivedAt;
    }

    /** The first callback for a payment: this one decides the payment. */
    public static BillerCallback first(
            Long paymentId, String billerReference, String result, String rawPayload, LocalDateTime receivedAt) {
        return new BillerCallback(paymentId, billerReference, result, rawPayload, false, receivedAt);
    }

    /** A callback for a payment that already had one: kept for the log, otherwise ignored. */
    public static BillerCallback duplicate(
            Long paymentId, String billerReference, String result, String rawPayload, LocalDateTime receivedAt) {
        return new BillerCallback(paymentId, billerReference, result, rawPayload, true, receivedAt);
    }

    public Long getId() {
        return id;
    }

    public Long getPaymentId() {
        return paymentId;
    }

    public String getBillerReference() {
        return billerReference;
    }

    public String getResult() {
        return result;
    }

    public String getRawPayload() {
        return rawPayload;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }
}
