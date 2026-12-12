package com.paylink.billers.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * One payable service of a biller, with the fields the customer must fill
 * in (table biller_services, FR-6, FR-7). A service can be paid only while
 * both the service and its biller are active.
 */
@Entity
@Table(name = "biller_services")
public class BillerService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biller_id", nullable = false, updatable = false)
    private Biller biller;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "min_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal maxAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CatalogStatus status;

    @OneToMany(mappedBy = "service", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ServiceInputField> inputFields = new ArrayList<>();

    protected BillerService() {
    }

    BillerService(Biller biller, String name, BigDecimal minAmount, BigDecimal maxAmount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Admin changes the service's name or amount limits (FR-6). */
    public void edit(String name, BigDecimal minAmount, BigDecimal maxAmount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Adds a field the customer fills in, for example the meter number. */
    public ServiceInputField addInputField(
            String fieldName, String label, boolean required, String validationRegex) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Checks what the customer typed against every field of this service.
     * Returns one message per problem; an empty list means the input is fine.
     */
    public List<String> validateInput(Map<String, String> input) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** True when the bill amount is inside this service's limits. */
    public boolean acceptsAmount(BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Customers can see and pay a service only while it and its biller are active. */
    public boolean isAvailable() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void disable() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void enable() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isActive() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Long getId() {
        return id;
    }

    public Biller getBiller() {
        return biller;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public CatalogStatus getStatus() {
        return status;
    }

    public List<ServiceInputField> getInputFields() {
        return Collections.unmodifiableList(inputFields);
    }
}
