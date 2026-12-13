package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.CatalogStatus;
import com.paylink.billers.domain.ServiceInputField;

import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/** The old and new values the audit log keeps for catalog changes, as JSON. */
final class CatalogAuditValues {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private CatalogAuditValues() {
    }

    static String of(Biller biller) {

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("code", biller.getCode());
        values.put("name", biller.getName());
        values.put("category", biller.getCategory());
        values.put("protocol", biller.getProtocol());
        values.put("status", biller.getStatus());
        return JSON.writeValueAsString(values);
    }

    static String of(BillerService service) {

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("name", service.getName());
        values.put("minAmount", service.getMinAmount());
        values.put("maxAmount", service.getMaxAmount());
        values.put("fields", service.getInputFields().stream().map(ServiceInputField::getFieldName).toList());
        values.put("status", service.getStatus());
        return JSON.writeValueAsString(values);
    }

    static String of(CatalogStatus status) {
        return JSON.writeValueAsString(Map.of("status", status));
    }
}
