package com.paylink.billers.application;

import java.math.BigDecimal;
import java.util.List;

/** A payable service and its input fields, as shown in the catalog (FR-7). */
public record ServiceView(
        Long id,
        String name,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        List<InputFieldView> inputFields) {
}
