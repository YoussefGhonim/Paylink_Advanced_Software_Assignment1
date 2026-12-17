package com.paylink.billers.application;

/** A field an admin adds to a service, for example the meter number. */
public record NewInputField(String fieldName, String label, boolean required, String validationRegex) {
}
