package com.paylink.billers.integration;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InputDataTest {

    @Test
    void shouldReadFieldsTypedByCustomer() {

        assertEquals(Map.of("meter_number", "12345678901"), InputData.parse("{\"meter_number\": \" 12345678901 \"}"));
    }

    @Test
    void shouldGiveNothingForMissingOrBrokenInput() {

        assertEquals(Map.of(), InputData.parse(null));
        assertEquals(Map.of(), InputData.parse("not json"));
        assertEquals(Map.of(), InputData.parse("[1, 2]"));
    }
}
