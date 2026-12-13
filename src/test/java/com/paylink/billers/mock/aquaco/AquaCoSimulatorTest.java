package com.paylink.billers.mock.aquaco;

import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.RecordingPause;
import com.paylink.billers.xml.SoapXml;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AquaCoSimulatorTest {

    private static final String ACCOUNT = "12345678";

    private MockSettings settings;
    private RecordingPause pause;
    private AquaCoSimulator aquaCo;

    @BeforeEach
    void setUp() {

        settings = new MockSettings(Duration.ofSeconds(3), Duration.ofSeconds(3));
        pause = new RecordingPause();
        MockBillBook bills = new MockBillBook(Map.of(ACCOUNT, new BigDecimal("180.00")));

        aquaCo = new AquaCoSimulator(bills, settings, pause);
    }

    @Test
    void shouldAnswerInquiryInItsOwnXmlFormat() {

        Element answer = send("<BillInquiryRequest><AccountNo>12345678</AccountNo></BillInquiryRequest>");

        assertEquals("BillInquiryResponse", answer.getLocalName());
        assertEquals(AquaCoSimulator.OK, SoapXml.text(answer, "ResultCode"));
        assertEquals("180.00", SoapXml.text(answer, "DueAmt"));
    }

    @Test
    void shouldBeSlow() {

        send("<BillInquiryRequest><AccountNo>12345678</AccountNo></BillInquiryRequest>");

        assertEquals(List.of(Duration.ofSeconds(3)), pause.pauses());
    }

    @Test
    void shouldAnswerUnknownAccountWithItsOwnErrorCode() {

        Element answer = send("<BillInquiryRequest><AccountNo>00000000</AccountNo></BillInquiryRequest>");

        assertEquals(AquaCoSimulator.ACCOUNT_NOT_FOUND, SoapXml.text(answer, "ResultCode"));
    }

    @Test
    void shouldTakePaymentUpToTheBill() {

        Element answer = send(payment("100.00", "PL-1"));

        assertEquals(AquaCoSimulator.OK, SoapXml.text(answer, "ResultCode"));
        assertTrue(SoapXml.text(answer, "ReceiptNo").startsWith("AQ-"));
        assertEquals("80.00", SoapXml.text(
                send("<BillInquiryRequest><AccountNo>12345678</AccountNo></BillInquiryRequest>"), "DueAmt"));
    }

    @Test
    void shouldRefusePaymentAboveTheBill() {

        Element answer = send(payment("180.01", "PL-2"));

        assertEquals(AquaCoSimulator.AMOUNT_EXCEEDS_BILL, SoapXml.text(answer, "ResultCode"));
    }

    @Test
    void shouldNeverPayTheSameTxnRefTwice() {

        send(payment("100.00", "PL-3"));
        Element second = send(payment("100.00", "PL-3"));

        assertEquals(AquaCoSimulator.OK, SoapXml.text(second, "ResultCode"));
        assertEquals("80.00", SoapXml.text(
                send("<BillInquiryRequest><AccountNo>12345678</AccountNo></BillInquiryRequest>"), "DueAmt"));
    }

    @Test
    void shouldReportStatusOfEarlierPayment() {

        send(payment("50.00", "PL-4"));

        Element status = send("<TxnStatusRequest><TxnRef>PL-4</TxnRef></TxnStatusRequest>");

        assertEquals("TxnStatusResponse", status.getLocalName());
        assertEquals(AquaCoSimulator.OK, SoapXml.text(status, "ResultCode"));
    }

    @Test
    void shouldRefuseEverythingWhenTesterSaysSo() {

        // hard case #3: AquaCo refuses the payment
        settings.setRefuseAll(true);

        Element answer = send(payment("50.00", "PL-5"));

        assertEquals(AquaCoSimulator.SERVICE_REFUSED, SoapXml.text(answer, "ResultCode"));
    }

    @Test
    void shouldRejectXmlWithDoctype() {

        Element answer = send("<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><x>&e;</x>");

        assertEquals(AquaCoSimulator.BAD_REQUEST, SoapXml.text(answer, "ResultCode"));
    }

    private Element send(String body) {

        String request = "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soap:Body>" + body + "</soap:Body></soap:Envelope>";

        return SoapXml.readBody(aquaCo.handle(request));
    }

    private static String payment(String amount, String txnRef) {

        return "<PayBillRequest><AccountNo>12345678</AccountNo><PaidAmt>" + amount
                + "</PaidAmt><TxnRef>" + txnRef + "</TxnRef></PayBillRequest>";
    }
}
