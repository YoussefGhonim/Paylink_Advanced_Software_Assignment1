package com.paylink.billers.integration.electroco;

import com.paylink.billers.integration.BillLookup;
import com.paylink.billers.integration.BillerAdapter;
import com.paylink.billers.integration.BillerTimeoutException;
import com.paylink.billers.integration.InputData;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.stereotype.Component;

import java.util.Map;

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

        String meterNumber = InputData.parse(request.inputData()).get("meter_number");

        if (meterNumber == null || meterNumber.isBlank()) {
            return BillerResult.refused("Meter number is missing");
        }

        ElectroCoPayAnswer answer;
        try {
            answer = api.pay(new ElectroCoPayCall(meterNumber, request.billAmount(), request.paymentReference()));
        } catch (BillerTimeoutException e) {
            return BillerResult.timeout();
        }

        if (answer == null) {
            return BillerResult.timeout();
        }

        return switch (String.valueOf(answer.status())) {
            case "PAID" -> BillerResult.success(answer.receiptNumber());
            case "REJECTED" -> BillerResult.refused("ElectroCo refused: " + answer.errorCode());
            default -> BillerResult.timeout();
        };
    }

    @Override
    public BillLookup inquire(Map<String, String> input) {

        String meterNumber = input.get("meter_number");

        if (meterNumber == null || meterNumber.isBlank()) {
            return BillLookup.notFound("Meter number is missing");
        }

        try {
            return api.findBill(meterNumber)
                    .map(bill -> BillLookup.found(bill.amountDue()))
                    .orElseGet(() -> BillLookup.notFound("ElectroCo does not know this meter"));

        } catch (BillerTimeoutException e) {
            return BillLookup.unavailable();
        }
    }
}
