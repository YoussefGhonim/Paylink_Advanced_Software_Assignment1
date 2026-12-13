package com.paylink.billers.mock.electroco;

import com.paylink.billers.mock.MockBillBook;
import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.mock.Pause;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * A fake ElectroCo (brief 2.4): REST/JSON, normally answers in under a
 * second, confirms payments at once. Payments are remembered by PayLink's
 * reference, so asking again (a retry or a status check) never pays twice.
 */
public class ElectroCoSimulator {

    public static final String METER_NOT_FOUND = "METER_NOT_FOUND";
    public static final String INVALID_AMOUNT = "INVALID_AMOUNT";
    public static final String SERVICE_REFUSED = "SERVICE_REFUSED";

    private final MockBillBook bills;
    private final MockSettings settings;
    private final Pause pause;
    private final Map<String, ElectroCoPaymentReply> paymentsByReference = new ConcurrentHashMap<>();
    private final AtomicLong receiptCounter = new AtomicLong(1000);

    public ElectroCoSimulator(MockBillBook bills, MockSettings settings, Pause pause) {
        this.bills = bills;
        this.settings = settings;
        this.pause = pause;
    }

    /** Bill inquiry by meter number. Empty when ElectroCo does not know the meter. */
    public Optional<ElectroCoBill> findBill(String meterNumber) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Pays a bill. ElectroCo does the work first and only then answers, so
     * when it is slow the payment may already be done while PayLink has
     * stopped waiting (hard case #2: the payment becomes Unknown).
     */
    public ElectroCoPaymentReply pay(ElectroCoPaymentRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Status check by PayLink's reference (used to re-query Unknown payments). */
    public Optional<ElectroCoPaymentReply> findPayment(String reference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
