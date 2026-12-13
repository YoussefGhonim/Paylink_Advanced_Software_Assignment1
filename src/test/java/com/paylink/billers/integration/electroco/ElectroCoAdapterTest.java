package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElectroCoAdapterTest {

    private static final BillerPaymentRequest PAYMENT = new BillerPaymentRequest(
            "PL-1", "ELECTROCO", 1L, "{\"meter_number\":\"12345678901\"}", new BigDecimal("350.00"));

    private final List<ElectroCoPayCall> calls = new ArrayList<>();

    @Test
    void shouldSendElectroCoItsOwnFields() {

        adapterAnswering(new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null)).pay(PAYMENT);

        assertEquals(List.of(new ElectroCoPayCall("12345678901", new BigDecimal("350.00"), "PL-1")), calls);
    }

    @Test
    void shouldTurnPaidIntoSuccessWithReceipt() {

        BillerResult result = adapterAnswering(new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null)).pay(PAYMENT);

        assertEquals(BillerResult.success("ELC-1"), result);
    }

    @Test
    void shouldTurnRejectedIntoRefused() {

        BillerResult result = adapterAnswering(
                new ElectroCoPayAnswer("PL-1", "REJECTED", null, "METER_NOT_FOUND")).pay(PAYMENT);

        assertEquals(BillerOutcome.REFUSED, result.outcome());
        assertTrue(result.message().contains("METER_NOT_FOUND"));
    }

    @Test
    void shouldTurnLateAnswerIntoTimeout() {

        // hard case #2: ElectroCo answers after 12 seconds, PayLink stopped waiting at 10
        ElectroCoAdapter adapter = new ElectroCoAdapter(call -> {
            throw new BillerTimeoutException("ELECTROCO", null);
        });

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(PAYMENT).outcome());
    }

    @Test
    void shouldRefuseWithoutCallingWhenMeterNumberIsMissing() {

        BillerPaymentRequest noMeter = new BillerPaymentRequest(
                "PL-2", "ELECTROCO", 1L, "{}", new BigDecimal("350.00"));

        BillerResult result = adapterAnswering(new ElectroCoPayAnswer("PL-2", "PAID", "ELC-2", null)).pay(noMeter);

        assertEquals(BillerOutcome.REFUSED, result.outcome());
        assertEquals(List.of(), calls);
    }

    private ElectroCoAdapter adapterAnswering(ElectroCoPayAnswer answer) {

        return new ElectroCoAdapter(call -> {
            calls.add(call);
            return answer;
        });
    }
}
