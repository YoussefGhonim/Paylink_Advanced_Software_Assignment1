package com.paylink.billers.integration.aquaco;

import com.paylink.billers.integration.BillLookup;
import com.paylink.billers.integration.BillerAdapter;
import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.integration.InputData;
import com.paylink.billers.xml.SoapXml;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Adapter for AquaCo (SOAP-style XML). AquaCo uses its own field names
 * (AccountNo, PaidAmt, TxnRef) and number codes: 0 means paid, any other
 * code means AquaCo refused, for example 205 = more than the bill.
 */
@Component
public class AquaCoAdapter implements BillerAdapter {

    public static final String CODE = "AQUACO";

    private static final String ACCOUNT_FIELD = "account_number";
    private static final String SUCCESS_CODE = "0";
    private static final String ACCOUNT_NOT_FOUND = "101";
    private static final String TXN_NOT_FOUND = "102";

    private final AquaCoApi api;

    public AquaCoAdapter(AquaCoApi api) {
        this.api = api;
    }

    @Override
    public String billerCode() {
        return CODE;
    }

    @Override
    public BillerResult pay(BillerPaymentRequest request) {

        Optional<String> account = InputData.field(InputData.parse(request.inputData()), ACCOUNT_FIELD);

        if (account.isEmpty()) {
            return BillerResult.refused("Account number is missing");
        }

        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("AccountNo", account.get());
        fields.put("PaidAmt", request.billAmount().toPlainString());
        fields.put("TxnRef", request.paymentReference());

        return toResult(exchange("PayBillRequest", fields));
    }

    @Override
    public BillerResult checkStatus(String paymentReference) {

        Element answer = exchange("TxnStatusRequest", Map.of("TxnRef", paymentReference));

        if (answer != null && TXN_NOT_FOUND.equals(SoapXml.text(answer, "ResultCode"))) {
            // AquaCo never got the payment, so nothing was paid
            return BillerResult.refused("AquaCo has no record of this payment");
        }

        return toResult(answer);
    }

    /** Sends one SOAP message; null when AquaCo did not answer or the answer cannot be read. */
    private Element exchange(String operation, Map<String, String> fields) {

        try {
            return SoapXml.readBody(api.send(SoapXml.envelope(operation, fields)));
        } catch (BillerTimeoutException | IllegalArgumentException e) {
            return null;
        }
    }

    /** AquaCo's result code as an outcome: 0 = paid, other codes = refused, nothing = unknown. */
    private static BillerResult toResult(Element answer) {

        String code = answer == null ? null : SoapXml.text(answer, "ResultCode");

        if (code == null) {
            return BillerResult.timeout();
        }

        if (SUCCESS_CODE.equals(code)) {
            return BillerResult.success(SoapXml.text(answer, "ReceiptNo"));
        }

        return BillerResult.refused("AquaCo refused (" + code + "): " + SoapXml.text(answer, "ResultDesc"));
    }

    @Override
    public BillLookup inquire(Map<String, String> input) {

        Optional<String> account = InputData.field(input, ACCOUNT_FIELD);

        if (account.isEmpty()) {
            return BillLookup.notFound("Account number is missing");
        }

        try {
            Element answer = SoapXml.readBody(
                    api.send(SoapXml.envelope("BillInquiryRequest", Map.of("AccountNo", account.get()))));
            String code = SoapXml.text(answer, "ResultCode");

            if (ACCOUNT_NOT_FOUND.equals(code)) {
                return BillLookup.notFound("AquaCo does not know this account");
            }

            String due = SoapXml.text(answer, "DueAmt");

            if (SUCCESS_CODE.equals(code) && due != null) {
                return BillLookup.found(new BigDecimal(due));
            }

            return BillLookup.unavailable();

        } catch (BillerTimeoutException | IllegalArgumentException e) {
            // no answer, unreadable XML, or a DueAmt that is not a number
            return BillLookup.unavailable();
        }
    }
}
