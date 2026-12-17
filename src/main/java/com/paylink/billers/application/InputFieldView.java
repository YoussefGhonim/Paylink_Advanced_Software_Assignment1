package com.paylink.billers.application;

import com.paylink.billers.domain.ServiceInputField;

/** A field the customer must fill in, as shown in the catalog (FR-7). */
public record InputFieldView(String fieldName, String label, boolean required, String validationRegex) {

    static InputFieldView from(ServiceInputField field) {

        return new InputFieldView(
                field.getFieldName(), field.getLabel(), field.isRequired(), field.getValidationRegex());
    }
}
