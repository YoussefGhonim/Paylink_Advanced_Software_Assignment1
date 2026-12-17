package com.paylink.billers.domain;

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
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A company whose bills customers pay through PayLink (table billers, FR-6).
 * The code (for example ELECTROCO) is how the rest of the system names the
 * biller: fee promotions, the payment flow and the integrations use it.
 */
@Entity
@Table(name = "billers")
public class Biller {

    private static final Pattern CODE_FORMAT = Pattern.compile("[A-Z][A-Z0-9_]{1,29}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30, updatable = false)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillerCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BillerProtocol protocol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CatalogStatus status;

    @OneToMany(mappedBy = "biller", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<BillerService> services = new ArrayList<>();

    protected Biller() {
    }

    public Biller(String code, String name, BillerCategory category, BillerProtocol protocol) {

        if (code == null || !CODE_FORMAT.matcher(code).matches()) {
            throw new IllegalArgumentException(
                    "Biller code must be 2 to 30 capital letters, digits or _ (for example ELECTROCO)");
        }

        this.code = code;
        this.status = CatalogStatus.ACTIVE;
        edit(name, category, protocol);
    }

    /** Admin changes the biller's details (FR-6). The code never changes. */
    public void edit(String name, BillerCategory category, BillerProtocol protocol) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Biller name is required");
        }

        if (category == null || protocol == null) {
            throw new IllegalArgumentException("Biller category and protocol are required");
        }

        this.name = name.trim();
        this.category = category;
        this.protocol = protocol;
    }

    /** Adds a service this biller offers, for example "Home electricity bill". */
    public BillerService addService(String serviceName, BigDecimal minAmount, BigDecimal maxAmount) {

        BillerService service = new BillerService(this, serviceName, minAmount, maxAmount);
        services.add(service);
        return service;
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

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public BillerCategory getCategory() {
        return category;
    }

    public BillerProtocol getProtocol() {
        return protocol;
    }

    public CatalogStatus getStatus() {
        return status;
    }

    public List<BillerService> getServices() {
        return Collections.unmodifiableList(services);
    }
}
