package com.paylink.billers.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillerServiceTest {

    private static final String METER_FORMAT = "[0-9]{11}";

    private Biller electroCo;
    private BillerService electricity;

    @BeforeEach
    void setUp() {

        electroCo = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);
        electricity = electroCo.addService("Home electricity bill", new BigDecimal("5.00"), new BigDecimal("10000.00"));
        electricity.addInputField("meter_number", "Meter number", true, METER_FORMAT);
    }

    @Test
    void shouldAcceptCorrectInput() {

        List<String> problems = electricity.validateInput(Map.of("meter_number", "12345678901"));

        assertTrue(problems.isEmpty());
    }

    @Test
    void shouldReportMissingRequiredField() {

        List<String> problems = electricity.validateInput(Map.of());

        assertEquals(List.of("Meter number is required"), problems);
    }

    @Test
    void shouldReportValueWithWrongFormat() {

        List<String> problems = electricity.validateInput(Map.of("meter_number", "12AB"));

        assertEquals(List.of("Meter number has the wrong format"), problems);
    }

    @Test
    void shouldAllowEmptyOptionalField() {

        electricity.addInputField("customer_note", "Note", false, null);

        List<String> problems = electricity.validateInput(Map.of("meter_number", "12345678901"));

        assertTrue(problems.isEmpty());
    }

    @Test
    void shouldRejectSameFieldTwice() {

        assertThrows(IllegalArgumentException.class, () ->
                electricity.addInputField("meter_number", "Meter number again", true, METER_FORMAT));
    }

    @Test
    void shouldRejectBrokenFormatRule() {

        assertThrows(IllegalArgumentException.class, () ->
                electricity.addInputField("account_number", "Account number", true, "[0-9"));
    }

    @Test
    void shouldRejectMaximumBelowMinimum() {

        assertThrows(IllegalArgumentException.class, () ->
                electroCo.addService("Broken service", new BigDecimal("100.00"), new BigDecimal("50.00")));
    }

    @Test
    void shouldAcceptOnlyAmountsInsideItsLimits() {

        assertTrue(electricity.acceptsAmount(new BigDecimal("5.00")));
        assertTrue(electricity.acceptsAmount(new BigDecimal("10000.00")));
        assertFalse(electricity.acceptsAmount(new BigDecimal("4.99")));
        assertFalse(electricity.acceptsAmount(new BigDecimal("10000.01")));
    }

    @Test
    void shouldBeAvailableOnlyWhileServiceAndBillerAreActive() {

        assertTrue(electricity.isAvailable());

        electricity.disable();
        assertFalse(electricity.isAvailable());

        electricity.enable();
        electroCo.disable();
        assertFalse(electricity.isAvailable());
    }
}
