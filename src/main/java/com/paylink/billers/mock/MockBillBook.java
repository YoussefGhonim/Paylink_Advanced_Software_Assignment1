package com.paylink.billers.mock;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The unpaid bills a fake biller knows about, by account (meter or customer number). */
public class MockBillBook {

    private final Map<String, BigDecimal> amountsDue = new ConcurrentHashMap<>();

    public MockBillBook(Map<String, BigDecimal> startingBills) {
        amountsDue.putAll(startingBills);
    }

    public boolean knows(String account) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Optional<BigDecimal> amountDue(String account) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Lowers the bill by the paid amount; it never goes below zero. */
    public void recordPayment(String account, BigDecimal amount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
