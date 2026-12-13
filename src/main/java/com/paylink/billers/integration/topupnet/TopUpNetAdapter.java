package com.paylink.billers.integration.topupnet;

import com.paylink.billers.integration.BillerAdapter;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Adapter for TopUpNet (asynchronous). TopUpNet first only says ACCEPTED,
 * so the payment stays SentToBiller (PENDING) until TopUpNet calls PayLink
 * back with the real result (FR-14).
 */
@Component
public class TopUpNetAdapter implements BillerAdapter {

    public static final String CODE = "TOPUPNET";

    private final TopUpNetApi api;
    private final String callbackUrl;

    public TopUpNetAdapter(
            TopUpNetApi api,
            @Value("${paylink.billers.topupnet.callback-url:http://localhost:${server.port:8080}/api/callbacks/topupnet}")
            String callbackUrl) {
        this.api = api;
        this.callbackUrl = callbackUrl;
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
