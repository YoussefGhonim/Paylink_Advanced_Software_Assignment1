package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillerAdapter;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.stereotype.Component;

/**
 * Adapter for ElectroCo (REST/JSON, amounts in pounds). Translates
 * PayLink's request into ElectroCo's fields and its answer back into
 * PayLink's outcomes. Only this class changes for ElectroCo v2.
 */
@Component
public class ElectroCoAdapter implements BillerAdapter {

    public static final String CODE = "ELECTROCO";

    private final ElectroCoApi api;

    public ElectroCoAdapter(ElectroCoApi api) {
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
