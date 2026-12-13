package com.paylink.billers.mock.aquaco;

import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.Pause;

import org.w3c.dom.Element;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A fake AquaCo (brief 2.4): SOAP-style XML, slow (2 to 4 seconds), its
 * own field names (AccountNo, DueAmt, PaidAmt, TxnRef) and its own number
 * codes for errors. It refuses to take more than the bill amount.
 */
public class AquaCoSimulator {

    public static final String OK = "0";
    public static final String ACCOUNT_NOT_FOUND = "101";
    public static final String TXN_NOT_FOUND = "102";
    public static final String AMOUNT_EXCEEDS_BILL = "205";
    public static final String INVALID_AMOUNT = "206";
    public static final String SERVICE_REFUSED = "300";
    public static final String BAD_REQUEST = "400";

    private final MockBillBook bills;
    private final MockSettings settings;
    private final Pause pause;
    private final Map<String, Map<String, String>> paymentsByTxnRef = new ConcurrentHashMap<>();
    private final AtomicLong receiptCounter = new AtomicLong(5000);

    public AquaCoSimulator(MockBillBook bills, MockSettings settings, Pause pause) {
        this.bills = bills;
        this.settings = settings;
        this.pause = pause;
    }

    /** Answers one SOAP request: bill inquiry, payment, or transaction status. */
    public String handle(String xmlRequest) {

        pause.pause(settings.nextDelay());

        Element request;
        try {
            request = SoapXml.readBody(xmlRequest);
        } catch (IllegalArgumentException e) {
            return fault("Response", BAD_REQUEST, "Request is not valid XML");
        }

        return switch (request.getLocalName()) {
            case "BillInquiryRequest" -> inquire(request);
            case "PayBillRequest" -> pay(request);
            case "TxnStatusRequest" -> status(request);
            default -> fault("Response", BAD_REQUEST, "Unknown operation " + request.getLocalName());
        };
    }

    private String inquire(Element request) {

        String account = SoapXml.text(request, "AccountNo");

        return bills.amountDue(account)
                .map(due -> answer("BillInquiryResponse", OK, "Success", Map.of(
                        "AccountNo", account,
                        "DueAmt", due.toPlainString())))
                .orElseGet(() -> fault("BillInquiryResponse", ACCOUNT_NOT_FOUND, "Account not found"));
    }

    private String pay(Element request) {

        String txnRef = SoapXml.text(request, "TxnRef");

        if (txnRef == null || txnRef.isBlank()) {
            return fault("PayBillResponse", BAD_REQUEST, "TxnRef is required");
        }

        // the same TxnRef twice gets the first answer again, it is never paid twice
        Map<String, String> result = paymentsByTxnRef.computeIfAbsent(txnRef, ref -> process(request, ref));

        return answer("PayBillResponse", result.get("ResultCode"), result.get("ResultDesc"), result);
    }

    private synchronized Map<String, String> process(Element request, String txnRef) {

        String account = SoapXml.text(request, "AccountNo");
        BigDecimal paid = parseAmount(SoapXml.text(request, "PaidAmt"));

        if (settings.isRefuseAll()) {
            return result(txnRef, SERVICE_REFUSED, "Payment refused by AquaCo", null);
        }

        if (!bills.knows(account)) {
            return result(txnRef, ACCOUNT_NOT_FOUND, "Account not found", null);
        }

        if (paid == null || paid.signum() <= 0) {
            return result(txnRef, INVALID_AMOUNT, "Invalid amount", null);
        }

        if (paid.compareTo(bills.amountDue(account).orElseThrow()) > 0) {
            return result(txnRef, AMOUNT_EXCEEDS_BILL, "Paid amount exceeds bill amount", null);
        }

        bills.recordPayment(account, paid);
        return result(txnRef, OK, "Success", "AQ-" + receiptCounter.incrementAndGet());
    }

    private String status(Element request) {

        String txnRef = SoapXml.text(request, "TxnRef");
        Map<String, String> result = txnRef == null ? null : paymentsByTxnRef.get(txnRef);

        if (result == null) {
            return fault("TxnStatusResponse", TXN_NOT_FOUND, "Transaction not found");
        }

        return answer("TxnStatusResponse", result.get("ResultCode"), result.get("ResultDesc"), result);
    }

    private static Map<String, String> result(String txnRef, String code, String description, String receipt) {

        Map<String, String> result = new LinkedHashMap<>();
        result.put("TxnRef", txnRef);
        result.put("ResultCode", code);
        result.put("ResultDesc", description);
        result.put("ReceiptNo", receipt);
        return result;
    }

    private static String answer(String element, String code, String description, Map<String, String> fields) {

        Map<String, String> children = new LinkedHashMap<>();
        children.put("ResultCode", code);
        children.put("ResultDesc", description);

        fields.forEach((name, value) -> {
            if (!children.containsKey(name)) {
                children.put(name, value);
            }
        });

        return SoapXml.envelope(element, children);
    }

    private static String fault(String element, String code, String description) {
        return answer(element, code, description, Map.of());
    }

    private static BigDecimal parseAmount(String text) {

        try {
            return text == null ? null : new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
