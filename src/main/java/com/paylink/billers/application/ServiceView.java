package com.paylink.billers.application;

import com.paylink.billers.domain.BillerService;

import java.math.BigDecimal;
import java.util.List;

/** A payable service and its input fields, as shown in the catalog (FR-7). */
public record ServiceView(
        Long id,
        String name,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        List<InputFieldView> inputFields) {

    static ServiceView from(BillerService service) {

        List<InputFieldView> fields = service.getInputFields().stream()
                .map(InputFieldView::from)
                .toList();

        return new ServiceView(
                service.getId(), service.getName(), service.getMinAmount(), service.getMaxAmount(), fields);
    }
}
