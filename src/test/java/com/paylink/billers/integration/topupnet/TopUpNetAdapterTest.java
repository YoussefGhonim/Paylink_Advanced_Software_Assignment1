package com.paylink.billers.integration.topupnet;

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

class TopUpNetAdapterTest {

    private static final String CALLBACK = "http://localhost:8080/api/callbacks/topupnet";
    private static final BillerPaymentRequest RECHARGE = new BillerPaymentRequest(
            "PL-1", "TOPUPNET", 3L, "{\"phone_number\":\"01012345678\"}", new BigDecimal("50.00"));

    private final FakeTopUpNet topUpNet = new FakeTopUpNet();
    private final TopUpNetAdapter adapter = new TopUpNetAdapter(topUpNet, CALLBACK);

    @Test
    void shouldTellTopUpNetWhereToCallBack() {

        topUpNet.answer = new TopUpAnswer("PL-1", "TUN-1", "ACCEPTED", null);

        adapter.pay(RECHARGE);

        assertEquals(List.of(new TopUpCall("01012345678", new BigDecimal("50.00"), "PL-1", CALLBACK)), topUpNet.calls);
    }

    @Test
    void shouldWaitForCallbackWhenOnlyAccepted() {

        topUpNet.answer = new TopUpAnswer("PL-1", "TUN-1", "ACCEPTED", null);

        assertEquals(BillerOutcome.PENDING, adapter.pay(RECHARGE).outcome());
    }

    @Test
    void shouldTurnRejectedIntoRefused() {

        topUpNet.answer = new TopUpAnswer("PL-1", null, "REJECTED", "Invalid phone number");

        assertEquals(BillerOutcome.REFUSED, adapter.pay(RECHARGE).outcome());
    }

    @Test
    void shouldTurnNoAnswerIntoTimeout() {

        topUpNet.late = true;

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(RECHARGE).outcome());
    }

    @Test
    void shouldLetCustomerChooseAmountSinceThereIsNoBill() {

        BillLookup lookup = adapter.inquire(Map.of("phone_number", "01012345678"));

        assertEquals(BillLookup.Status.NO_BILL, lookup.status());
    }

    @Test
    void shouldReportFinishedRechargeOnRequery() {

        topUpNet.record = new TopUpAnswer("PL-1", "TUN-1", "SUCCESS", null);

        assertEquals(BillerResult.success("TUN-1"), adapter.checkStatus("PL-1"));
    }

    @Test
    void shouldKeepWaitingWhenRechargeIsStillAccepted() {

        topUpNet.record = new TopUpAnswer("PL-1", "TUN-1", "ACCEPTED", null);

        assertEquals(BillerOutcome.PENDING, adapter.checkStatus("PL-1").outcome());
    }

    /** A fake TopUpNet wire: answers what the test sets, or is too late. */
    private static final class FakeTopUpNet implements TopUpNetApi {

        private final List<TopUpCall> calls = new ArrayList<>();
        private TopUpAnswer answer;
        private TopUpAnswer record;
        private boolean late;

        @Override
        public TopUpAnswer topUp(TopUpCall call) {

            if (late) {
                throw new BillerTimeoutException("TOPUPNET", null);
            }

            calls.add(call);
            return answer;
        }

        @Override
        public Optional<TopUpAnswer> findTopUp(String reference) {

            if (late) {
                throw new BillerTimeoutException("TOPUPNET", null);
            }

            return Optional.ofNullable(record);
        }
    }
}
