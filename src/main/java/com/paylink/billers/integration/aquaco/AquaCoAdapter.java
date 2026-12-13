package com.paylink.billers.integration.aquaco;

import com.paylink.billers.integration.BillerAdapter;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.stereotype.Component;

/**
 * Adapter for AquaCo (SOAP-style XML). AquaCo uses its own field names
 * (AccountNo, PaidAmt, TxnRef) and number codes: 0 means paid, any other
 * code means AquaCo refused, for example 205 = more than the bill.
 */
@Component
public class AquaCoAdapter implements BillerAdapter {

    public static final String CODE = "AQUACO";

    private static final String PAID = "0";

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
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
