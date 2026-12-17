package com.paylink.billers.application;

import com.paylink.payments.application.port.BillerResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A fake of Member 2's payments for tests: knows some payments and records every answer it gets. */
public class RecordingPaymentUpdates implements PaymentUpdates {

    private final Map<String, Long> paymentIds;
    private final List<BillerResult> answers = new ArrayList<>();

    public RecordingPaymentUpdates(Map<String, Long> paymentIds) {
        this.paymentIds = paymentIds;
    }

    @Override
    public Optional<Long> findPaymentId(String paymentReference) {
        return Optional.ofNullable(paymentIds.get(paymentReference));
    }

    @Override
    public void billerAnswered(String paymentReference, BillerResult result) {
        answers.add(result);
    }

    public List<BillerResult> answers() {
        return answers;
    }
}
