package com.paylink.billers.mock.electroco;

import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.RecordingPause;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElectroCoSimulatorTest {

    private static final String METER = "12345678901";

    private MockSettings settings;
    private RecordingPause pause;
    private ElectroCoSimulator electroCo;

    @BeforeEach
    void setUp() {

        settings = new MockSettings(Duration.ZERO, Duration.ZERO);
        pause = new RecordingPause();
        MockBillBook bills = new MockBillBook(Map.of(METER, new BigDecimal("350.00")));

        electroCo = new ElectroCoSimulator(bills, settings, pause);
    }

    @Test
    void shouldShowBillOfKnownMeter() {

        ElectroCoBill bill = electroCo.findBill(METER).orElseThrow();

        assertEquals(new BigDecimal("350.00"), bill.amountDue());
        assertEquals("EGP", bill.currency());
    }

    @Test
    void shouldNotFindUnknownMeter() {

        assertEquals(Optional.empty(), electroCo.findBill("99999999999"));
    }

    @Test
    void shouldPayAndLowerTheBill() {

        ElectroCoPaymentReply reply = electroCo.pay(
                new ElectroCoPaymentRequest(METER, new BigDecimal("350.00"), "PL-1"));

        assertTrue(reply.isPaid());
        assertTrue(reply.receiptNumber().startsWith("ELC-"));
        assertEquals(new BigDecimal("0.00"), electroCo.findBill(METER).orElseThrow().amountDue());
    }

    @Test
    void shouldNeverPayTheSameReferenceTwice() {

        ElectroCoPaymentRequest request = new ElectroCoPaymentRequest(METER, new BigDecimal("100.00"), "PL-2");

        ElectroCoPaymentReply first = electroCo.pay(request);
        ElectroCoPaymentReply second = electroCo.pay(request);

        assertEquals(first, second);
        assertEquals(new BigDecimal("250.00"), electroCo.findBill(METER).orElseThrow().amountDue());
    }

    @Test
    void shouldRejectUnknownMeter() {

        ElectroCoPaymentReply reply = electroCo.pay(
                new ElectroCoPaymentRequest("99999999999", new BigDecimal("10.00"), "PL-3"));

        assertFalse(reply.isPaid());
        assertEquals(ElectroCoSimulator.METER_NOT_FOUND, reply.errorCode());
    }

    @Test
    void shouldRefuseEverythingWhenTesterSaysSo() {

        settings.setRefuseAll(true);

        ElectroCoPaymentReply reply = electroCo.pay(
                new ElectroCoPaymentRequest(METER, new BigDecimal("10.00"), "PL-4"));

        assertEquals(ElectroCoSimulator.SERVICE_REFUSED, reply.errorCode());
        assertEquals(new BigDecimal("350.00"), electroCo.findBill(METER).orElseThrow().amountDue());
    }

    @Test
    void shouldPayFirstAndAnswerLateWhenSlow() {

        // hard case #2: ElectroCo takes 12 seconds, but the payment is already done
        settings.setDelay(Duration.ofSeconds(12), Duration.ofSeconds(12));

        electroCo.pay(new ElectroCoPaymentRequest(METER, new BigDecimal("50.00"), "PL-5"));

        assertEquals(List.of(Duration.ofSeconds(12)), pause.pauses());
        assertTrue(electroCo.findPayment("PL-5").orElseThrow().isPaid());
    }
}
