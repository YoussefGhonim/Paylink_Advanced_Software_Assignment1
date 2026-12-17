package com.paylink.billers.application;

import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.CatalogStatus;

import java.math.BigDecimal;
import java.util.List;

/** A service as the admin sees it, disabled ones included. */
public record AdminServiceView(
        Long id,
        String name,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        CatalogStatus status,
        List<InputFieldView> inputFields) {

    static AdminServiceView from(BillerService service) {

        return new AdminServiceView(
                service.getId(),
                service.getName(),
                service.getMinAmount(),
                service.getMaxAmount(),
                service.getStatus(),
                service.getInputFields().stream().map(InputFieldView::from).toList());
    }
}
