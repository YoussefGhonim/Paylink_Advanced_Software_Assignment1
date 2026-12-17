package com.paylink.billers.integration;

import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import java.util.Map;

/**
 * Adapter pattern: every biller speaks its own language (JSON, SOAP XML,
 * callbacks), but PayLink talks to all of them through this one interface.
 * Each adapter translates PayLink's request into the biller's format and
 * the biller's answer back into one of PayLink's four outcomes.
 * A new biller needs only a new adapter and a catalog row (hard case #8).
 */
public interface BillerAdapter {

    /** The biller code this adapter speaks for, for example ELECTROCO. */
    String billerCode();

    BillerResult pay(BillerPaymentRequest request);

    /**
     * Asks the biller how much is due (FR-8). The input holds what the
     * customer typed, by field name. Billers without bills, such as mobile
     * recharge, keep this default: the customer chooses the amount.
     */
    default BillLookup inquire(Map<String, String> input) {
        return BillLookup.noBill();
    }

    /**
     * Asks the biller what happened to a payment PayLink sent earlier
     * (re-query of an Unknown payment, FR-13). TIMEOUT means "still no
     * clear answer"; billers that cannot be asked keep this default.
     */
    default BillerResult checkStatus(String paymentReference) {
        return BillerResult.timeout();
    }
}
