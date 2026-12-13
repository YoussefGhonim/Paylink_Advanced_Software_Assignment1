package com.paylink.billers.integration;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * Reads what the customer typed for a payment. The payment keeps it as a
 * JSON text such as {"meter_number":"12345678901"}; the field names come
 * from the catalog (service_input_fields).
 */
public final class InputData {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private InputData() {
    }

    /** The fields as text; empty when there is no input or it is not a JSON object. */
    public static Map<String, String> parse(String json) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
