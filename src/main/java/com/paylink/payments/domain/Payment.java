package com.paylink.payments.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A bill payment saved in the database (table payments).
 * State changes go through PaymentLifecycle (State pattern),
 * and every change is recorded as a PaymentEvent.
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40, updatable = false)
    private String reference;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private Long customerId;

    @Column(name = "agent_id", updatable = false)
    private Long agentId;

    @Column(name = "wallet_id", nullable = false, updatable = false)
    private Long walletId;

    @Column(name = "service_id", nullable = false, updatable = false)
    private Long serviceId;

    @Column(name = "idempotency_key", nullable = false, length = 100, updatable = false)
    private String idempotencyKey;

    @Column(name = "request_hash", nullable = false, length = 64, updatable = false)
    private String requestHash;

    @Column(name = "input_data", updatable = false, columnDefinition = "TEXT")
    private String inputData;

    @Column(name = "bill_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal billAmount;

    @Column(name = "fee_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal feeAmount;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2, updatable = false)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "biller_reference", length = 100)
    private String billerReference;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "payment", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<PaymentEvent> events = new ArrayList<>();

    protected Payment() {
    }

    public Payment(
            String reference,
            Long customerId,
            Long agentId,
            Long walletId,
            Long serviceId,
            String idempotencyKey,
            String requestHash,
            String inputData,
            BigDecimal billAmount,
            BigDecimal feeAmount) {

        if (reference == null || reference.isBlank()
                || idempotencyKey == null || idempotencyKey.isBlank()
                || requestHash == null || requestHash.isBlank()) {
            throw new IllegalArgumentException(
                    "Reference, idempotency key and request hash are required");
        }

        if (customerId == null || walletId == null || serviceId == null) {
            throw new IllegalArgumentException(
                    "Customer, wallet and service are required");
        }

        if (billAmount == null || billAmount.signum() <= 0) {
            throw new IllegalArgumentException("Bill amount must be positive");
        }

        if (feeAmount == null || feeAmount.signum() < 0) {
            throw new IllegalArgumentException("Fee cannot be negative");
        }

        this.reference = reference;
        this.customerId = customerId;
        this.agentId = agentId;
        this.walletId = walletId;
        this.serviceId = serviceId;
        this.idempotencyKey = idempotencyKey;
        this.requestHash = requestHash;
        this.inputData = inputData;
        this.billAmount = toMoney(billAmount);
        this.feeAmount = toMoney(feeAmount);
        this.totalAmount = this.billAmount.add(this.feeAmount);
        this.status = PaymentStatus.INITIATED;
        this.retryCount = 0;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;

        events.add(new PaymentEvent(this, null, PaymentStatus.INITIATED, "Payment created"));
    }

    // ---------- state changes (each goes through the State pattern) ----------

    public void holdFunds() {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.holdFunds();

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
    }

    public void reject(String reason) {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.reject(reason);

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
        failureReason = reason;
    }

    public void sendToBiller() {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.sendToBiller();

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
    }

    public void complete(String billerReference) {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.complete();

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
        this.billerReference = billerReference;
    }

    public void fail(String reason) {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.fail(reason);

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
        failureReason = reason;
    }

    public void markUnknown() {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.markUnknown();

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
    }

    public void refund() {

        PaymentLifecycle lifecycle = PaymentLifecycle.resume(status);
        lifecycle.refund();

        for (PaymentTransition transition : lifecycle.getTransitions()) {
            events.add(new PaymentEvent(
                    this, transition.from(), transition.to(), transition.reason()));
        }

        status = lifecycle.getStatus();
        updatedAt = LocalDateTime.now();
    }

    private static BigDecimal toMoney(BigDecimal amount) {

        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Amounts must have at most two decimal places");
        }
    }

    // ---------- getters ----------

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getAgentId() {
        return agentId;
    }

    public Long getWalletId() {
        return walletId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getRequestHash() {
        return requestHash;
    }

    public String getInputData() {
        return inputData;
    }

    public BigDecimal getBillAmount() {
        return billAmount;
    }

    public BigDecimal getFeeAmount() {
        return feeAmount;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getBillerReference() {
        return billerReference;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public LocalDateTime getNextRetryAt() {
        return nextRetryAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public List<PaymentEvent> getEvents() {
        return Collections.unmodifiableList(events);
    }
}
