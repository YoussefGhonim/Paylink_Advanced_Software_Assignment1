package com.paylink.payments.domain;

import java.math.BigDecimal;
import java.util.List;

public class Payment {

    public Payment(
            String reference,
            Long customerId,
            Long agentId,
            Long walletId,
            Long serviceId,
            String idempotencyKey,
            String requestHash,
            String inputData,
            BigDecimal billAmount,
            BigDecimal feeAmount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public PaymentStatus getStatus() {
        return null;
    }

    public BigDecimal getBillAmount() {
        return null;
    }

    public BigDecimal getFeeAmount() {
        return null;
    }

    public BigDecimal getTotalAmount() {
        return null;
    }

    public int getRetryCount() {
        return -1;
    }

    public String getBillerReference() {
        return null;
    }

    public String getFailureReason() {
        return null;
    }

    public List<PaymentEvent> getEvents() {
        return null;
    }

    public void holdFunds() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void reject(String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void sendToBiller() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void complete(String billerReference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void fail(String reason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void markUnknown() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void refund() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
