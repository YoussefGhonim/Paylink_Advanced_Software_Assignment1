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

import static org.junit.jupiter.api.Assertions.assertEquals;

class TopUpNetAdapterTest {

    private static final String CALLBACK = "http://localhost:8080/api/callbacks/topupnet";
    private static final BillerPaymentRequest RECHARGE = new BillerPaymentRequest(
            "PL-1", "TOPUPNET", 3L, "{\"phone_number\":\"01012345678\"}", new BigDecimal("50.00"));

    private final List<TopUpCall> calls = new ArrayList<>();

    @Test
    void shouldTellTopUpNetWhereToCallBack() {

        adapterAnswering(new TopUpAnswer("PL-1", "TUN-1", "ACCEPTED", null)).pay(RECHARGE);

        assertEquals(List.of(new TopUpCall("01012345678", new BigDecimal("50.00"), "PL-1", CALLBACK)), calls);
    }

    @Test
    void shouldWaitForCallbackWhenOnlyAccepted() {

        BillerResult result = adapterAnswering(new TopUpAnswer("PL-1", "TUN-1", "ACCEPTED", null)).pay(RECHARGE);

        assertEquals(BillerOutcome.PENDING, result.outcome());
    }

    @Test
    void shouldTurnRejectedIntoRefused() {

        BillerResult result = adapterAnswering(
                new TopUpAnswer("PL-1", null, "REJECTED", "Invalid phone number")).pay(RECHARGE);

        assertEquals(BillerOutcome.REFUSED, result.outcome());
    }

    @Test
    void shouldTurnNoAnswerIntoTimeout() {

        TopUpNetAdapter adapter = new TopUpNetAdapter(call -> {
            throw new BillerTimeoutException("TOPUPNET", null);
        }, CALLBACK);

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(RECHARGE).outcome());
    }

    @Test
    void shouldLetCustomerChooseAmountSinceThereIsNoBill() {

        BillLookup lookup = adapterAnswering(null).inquire(Map.of("phone_number", "01012345678"));

        assertEquals(BillLookup.Status.NO_BILL, lookup.status());
    }

    private TopUpNetAdapter adapterAnswering(TopUpAnswer answer) {

        return new TopUpNetAdapter(call -> {
            calls.add(call);
            return answer;
        }, CALLBACK);
    }
}
