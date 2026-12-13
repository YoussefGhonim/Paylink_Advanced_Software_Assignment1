package com.paylink.billers.integration.aquaco;

import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.mock.aquaco.SoapXml;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AquaCoAdapterTest {

    private static final BillerPaymentRequest PAYMENT = new BillerPaymentRequest(
            "PL-1", "AQUACO", 2L, "{\"account_number\":\"12345678\"}", new BigDecimal("180.00"));

    private final List<String> sent = new ArrayList<>();

    @Test
    void shouldSendAquaCoXmlWithItsOwnFieldNames() {

        adapterAnswering("0", "Success", "AQ-1").pay(PAYMENT);

        Element request = SoapXml.readBody(sent.get(0));
        assertEquals("PayBillRequest", request.getLocalName());
        assertEquals("12345678", SoapXml.text(request, "AccountNo"));
        assertEquals("180.00", SoapXml.text(request, "PaidAmt"));
        assertEquals("PL-1", SoapXml.text(request, "TxnRef"));
    }

    @Test
    void shouldTurnCodeZeroIntoSuccessWithReceipt() {

        assertEquals(BillerResult.success("AQ-1"), adapterAnswering("0", "Success", "AQ-1").pay(PAYMENT));
    }

    @Test
    void shouldTurnAquaCoErrorCodeIntoRefused() {

        // hard case #3: AquaCo refuses, the payment fails and the hold is released
        BillerResult result = adapterAnswering("205", "Paid amount exceeds bill amount", null).pay(PAYMENT);

        assertEquals(BillerOutcome.REFUSED, result.outcome());
        assertTrue(result.message().contains("205"));
    }

    @Test
    void shouldTurnNoAnswerIntoTimeout() {

        AquaCoAdapter adapter = new AquaCoAdapter(xml -> {
            throw new BillerTimeoutException("AQUACO", null);
        });

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(PAYMENT).outcome());
    }

    @Test
    void shouldTurnUnreadableAnswerIntoTimeout() {

        AquaCoAdapter adapter = new AquaCoAdapter(xml -> "<html>Gateway error");

        assertEquals(BillerOutcome.TIMEOUT, adapter.pay(PAYMENT).outcome());
    }

    private AquaCoAdapter adapterAnswering(String code, String description, String receipt) {

        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("ResultCode", code);
        fields.put("ResultDesc", description);
        fields.put("TxnRef", "PL-1");
        fields.put("ReceiptNo", receipt);

        return new AquaCoAdapter(xml -> {
            sent.add(xml);
            return SoapXml.envelope("PayBillResponse", fields);
        });
    }
}
