package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillLookup;
import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElectroCoAdapterTest {

    private static final BillerPaymentRequest PAYMENT = new BillerPaymentRequest(
            "PL-1", "ELECTROCO", 1L, "{\"meter_number\":\"12345678901\"}", new BigDecimal("350.00"));
    private static final Map<String, String> METER = Map.of("meter_number", "12345678901");

    private final FakeElectroCo electroCo = new FakeElectroCo();
    private final ElectroCoAdapter adapter = new ElectroCoAdapter(electroCo);

    @Test
    void shouldSendElectroCoItsOwnFields() {

        electroCo.payAnswer = new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null);

        adapter.pay(PAYMENT);

        assertEquals(List.of(new ElectroCoPayCall("12345678901", new BigDecimal("350.00"), "PL-1")), electroCo.calls);
    }

    @Test
    void shouldTurnPaidIntoSuccessWithReceipt() {

        electroCo.payAnswer = new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null);

        assertEquals(BillerResult.success("ELC-1"), adapter.pay(PAYMENT));
    }

    @Test
    void shouldTurnRejectedIntoRefused() {

        electroCo.payAnswer = new ElectroCoPayAnswer("PL-1", "REJECTED", null, "METER_NOT_FOUND");

        BillerResult result = adapter.pay(PAYMENT);

        assertEquals(BillerOutcome.REFUSED, result.outcome());
        assertTrue(result.message().contains("METER_NOT_FOUND"));
    }

    @Test
    void shouldTurnLateAnswerIntoTimeout() {

        // hard case #2: ElectroCo answers after 12 seconds, PayLink stopped waiting at 10
        electroCo.late = true;

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(PAYMENT).outcome());
    }

    @Test
    void shouldRefuseWithoutCallingWhenMeterNumberIsMissing() {

        BillerPaymentRequest noMeter = new BillerPaymentRequest(
                "PL-2", "ELECTROCO", 1L, "{}", new BigDecimal("350.00"));

        assertEquals(BillerOutcome.REFUSED, adapter.pay(noMeter).outcome());
        assertEquals(List.of(), electroCo.calls);
    }

    @Test
    void shouldReadAmountDueFromElectroCo() {

        electroCo.bill = new ElectroCoBillAnswer("12345678901", new BigDecimal("350.00"), "EGP");

        assertEquals(BillLookup.found(new BigDecimal("350.00")), adapter.inquire(METER));
    }

    @Test
    void shouldReportUnknownMeter() {

        assertEquals(BillLookup.Status.NOT_FOUND, adapter.inquire(METER).status());
    }

    @Test
    void shouldReportElectroCoUnavailableWhenInquiryTimesOut() {

        electroCo.late = true;

        assertEquals(BillLookup.Status.UNAVAILABLE, adapter.inquire(METER).status());
    }

    @Test
    void shouldReportPaymentElectroCoConfirmsOnRequery() {

        // hard case #2, later: PayLink asks again and ElectroCo says it was paid
        electroCo.paymentRecord = new ElectroCoPayAnswer("PL-1", "PAID", "ELC-1", null);

        assertEquals(BillerResult.success("ELC-1"), adapter.checkStatus("PL-1"));
    }

    @Test
    void shouldTreatPaymentElectroCoNeverGotAsNotPaid() {

        assertEquals(BillerOutcome.REFUSED, adapter.checkStatus("PL-1").outcome());
    }

    @Test
    void shouldStayUnknownWhenRequeryTimesOut() {

        electroCo.late = true;

        assertEquals(BillerOutcome.TIMEOUT, adapter.checkStatus("PL-1").outcome());
    }

    /** A fake ElectroCo wire: answers what the test sets, or is too late. */
    private static final class FakeElectroCo implements ElectroCoApi {

        private final List<ElectroCoPayCall> calls = new ArrayList<>();
        private ElectroCoPayAnswer payAnswer;
        private ElectroCoBillAnswer bill;
        private ElectroCoPayAnswer paymentRecord;
        private boolean late;

        @Override
        public ElectroCoPayAnswer pay(ElectroCoPayCall call) {

            if (late) {
                throw new BillerTimeoutException("ELECTROCO", null);
            }

            calls.add(call);
            return payAnswer;
        }

        @Override
        public Optional<ElectroCoBillAnswer> findBill(String meterNumber) {

            if (late) {
                throw new BillerTimeoutException("ELECTROCO", null);
            }

            return Optional.ofNullable(bill);
        }

        @Override
        public Optional<ElectroCoPayAnswer> findPayment(String reference) {

            if (late) {
                throw new BillerTimeoutException("ELECTROCO", null);
            }

            return Optional.ofNullable(paymentRecord);
        }
    }
}
