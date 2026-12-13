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

        if (biller == null) {
            throw new IllegalArgumentException("Biller is required");
        }

        this.biller = biller;
        this.status = CatalogStatus.ACTIVE;
        edit(name, minAmount, maxAmount);
    }

    /** Admin changes the service's name or amount limits (FR-6). */
    public void edit(String name, BigDecimal minAmount, BigDecimal maxAmount) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Service name is required");
        }

        if (minAmount == null || maxAmount == null || minAmount.signum() <= 0) {
            throw new IllegalArgumentException("Service amount limits must be positive");
        }

        if (maxAmount.compareTo(minAmount) < 0) {
            throw new IllegalArgumentException("Maximum amount cannot be below minimum amount");
        }

        this.name = name.trim();
        this.minAmount = minAmount;
        this.maxAmount = maxAmount;
    }

    /** Adds a field the customer fills in, for example the meter number. */
    public ServiceInputField addInputField(
            String fieldName, String label, boolean required, String validationRegex) {

        boolean alreadyThere = inputFields.stream()
                .anyMatch(field -> field.getFieldName().equals(fieldName));

        if (alreadyThere) {
            throw new IllegalArgumentException("Field " + fieldName + " already exists");
        }

        ServiceInputField field = new ServiceInputField(this, fieldName, label, required, validationRegex);
        inputFields.add(field);
        return field;
    }

    /**
     * Checks what the customer typed against every field of this service.
     * Returns one message per problem; an empty list means the input is fine.
     */
    public List<String> validateInput(Map<String, String> input) {

        Map<String, String> values = input == null ? Map.of() : input;
        List<String> problems = new ArrayList<>();

        for (ServiceInputField field : inputFields) {
            field.check(values.get(field.getFieldName())).ifPresent(problems::add);
        }

        return problems;
    }

    /** True when the bill amount is inside this service's limits. */
    public boolean acceptsAmount(BigDecimal amount) {

        return amount != null
                && amount.compareTo(minAmount) >= 0
                && amount.compareTo(maxAmount) <= 0;
    }

    /** Customers can see and pay a service only while it and its biller are active. */
    public boolean isAvailable() {
        return isActive() && biller.isActive();
    }

    public void disable() {
        this.status = CatalogStatus.DISABLED;
    }

    public void enable() {
        this.status = CatalogStatus.ACTIVE;
    }

    /** Enables or disables in one call (admin screens). */
    public void setActive(boolean active) {

        if (active) {
            enable();
        } else {
            disable();
        }
    }

    public boolean isActive() {
        return status == CatalogStatus.ACTIVE;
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
