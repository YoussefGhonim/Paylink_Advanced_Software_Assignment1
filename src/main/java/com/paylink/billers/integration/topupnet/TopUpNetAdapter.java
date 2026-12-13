package com.paylink.billers.integration.topupnet;

import com.paylink.billers.integration.BillerAdapter;
import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.integration.InputData;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;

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

        Optional<String> phoneNumber = InputData.field(InputData.parse(request.inputData()), "phone_number");

        if (phoneNumber.isEmpty()) {
            return BillerResult.refused("Mobile number is missing");
        }

        TopUpAnswer answer;
        try {
            answer = api.topUp(new TopUpCall(
                    phoneNumber.get(), request.billAmount(), request.paymentReference(), callbackUrl));
        } catch (BillerTimeoutException e) {
            return BillerResult.timeout();
        }

        if (answer == null) {
            return BillerResult.timeout();
        }

        return switch (String.valueOf(answer.status())) {
            case "ACCEPTED" -> BillerResult.pending();
            case "SUCCESS" -> BillerResult.success(answer.transactionId());
            case "REJECTED", "FAILED" -> BillerResult.refused("TopUpNet refused: " + answer.reason());
            default -> BillerResult.timeout();
        };
    }
}
