package com.paylink.billers.mock.aquaco;

import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.Pause;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
