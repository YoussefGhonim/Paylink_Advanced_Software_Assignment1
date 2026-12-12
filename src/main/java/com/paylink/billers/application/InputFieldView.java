package com.paylink.billers.application;

/** A field the customer must fill in, as shown in the catalog (FR-7). */
public record InputFieldView(String fieldName, String label, boolean required, String validationRegex) {
}
