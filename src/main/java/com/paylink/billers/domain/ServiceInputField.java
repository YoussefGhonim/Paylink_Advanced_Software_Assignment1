package com.paylink.billers.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * One value the customer types for a service, for example the meter number
 * (table service_input_fields, FR-7). The optional regular expression says
 * what a valid value looks like, so bad input is refused before PayLink
 * ever calls the biller.
 */
@Entity
@Table(name = "service_input_fields")
public class ServiceInputField {

    private static final Pattern FIELD_NAME_FORMAT = Pattern.compile("[a-z][a-z0-9_]{0,49}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false, updatable = false)
    private BillerService service;

    @Column(name = "field_name", nullable = false, length = 50, updatable = false)
    private String fieldName;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(nullable = false)
    private boolean required;

    @Column(name = "validation_regex", length = 200)
    private String validationRegex;

    protected ServiceInputField() {
    }

    ServiceInputField(
            BillerService service, String fieldName, String label, boolean required, String validationRegex) {

        if (fieldName == null || !FIELD_NAME_FORMAT.matcher(fieldName).matches()) {
            throw new IllegalArgumentException(
                    "Field name must be lower case letters, digits or _ (for example meter_number)");
        }

        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Field label is required");
        }

        if (validationRegex != null) {
            try {
                Pattern.compile(validationRegex);
            } catch (PatternSyntaxException e) {
                throw new IllegalArgumentException("Field " + fieldName + " has an invalid format rule", e);
            }
        }

        this.service = service;
        this.fieldName = fieldName;
        this.label = label.trim();
        this.required = required;
        this.validationRegex = validationRegex;
    }

    /** Returns a problem message, or nothing when the value is acceptable. */
    public Optional<String> check(String value) {

        if (value == null || value.isBlank()) {
            return required ? Optional.of(label + " is required") : Optional.empty();
        }

        if (validationRegex != null && !value.trim().matches(validationRegex)) {
            return Optional.of(label + " has the wrong format");
        }

        return Optional.empty();
    }

    public Long getId() {
        return id;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getLabel() {
        return label;
    }

    public boolean isRequired() {
        return required;
    }

    public String getValidationRegex() {
        return validationRegex;
    }
}
