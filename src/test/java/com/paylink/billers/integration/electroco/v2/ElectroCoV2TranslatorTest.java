package com.paylink.billers.integration.electroco.v2;

import com.paylink.billers.integration.electroco.ElectroCoBillAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayAnswer;
import com.paylink.billers.integration.electroco.ElectroCoPayCall;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ElectroCoV2TranslatorTest {

    @Test
    void shouldTurnPoundsIntoPiasters() {

        assertEquals(35000L, ElectroCoV2Translator.toPiasters(new BigDecimal("350.00")));
        assertEquals(35050L, ElectroCoV2Translator.toPiasters(new BigDecimal("350.50")));
        assertEquals(50L, ElectroCoV2Translator.toPiasters(new BigDecimal("0.5")));
    }

    @Test
    void shouldRefusePartOfAPiasterInsteadOfRounding() {

        assertThrows(IllegalArgumentException.class, () ->
                ElectroCoV2Translator.toPiasters(new BigDecimal("350.005")));
    }

    @Test
    void shouldTurnPiastersBackIntoPounds() {

        assertEquals(new BigDecimal("350.50"), ElectroCoV2Translator.toPounds(35050L));
    }

    @Test
    void shouldUseV2FieldNamesForPayment() {

        V2PaymentRequest request = ElectroCoV2Translator.toV2(
                new ElectroCoPayCall("12345678901", new BigDecimal("350.00"), "PL-1"));

        assertEquals(new V2PaymentRequest("12345678901", 35000L, "PL-1"), request);
    }

    @Test
    void shouldReadV2AnswersAsTheAdapterExpects() {

        assertEquals(new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null),
                ElectroCoV2Translator.fromV2(new V2PaymentResult("PL-1", "ACCEPTED", "ELC-1", null)));
        assertEquals(new ElectroCoPayAnswer("PL-1", "REJECTED", null, "METER_NOT_FOUND"),
                ElectroCoV2Translator.fromV2(new V2PaymentResult("PL-1", "DECLINED", null, "METER_NOT_FOUND")));
    }

    @Test
    void shouldReadV2BillInPounds() {

        ElectroCoBillAnswer bill = ElectroCoV2Translator.fromV2(new V2Bill("12345678901", 35000L, "EGP"));

        assertEquals(new BigDecimal("350.00"), bill.amountDue());
    }
}
