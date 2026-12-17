package com.paylink.payments.application;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Everything support needs to investigate a payment, including its full
 * state history (FR-20).
 */
public record PaymentDetails(
        PaymentView payment,
        Long customerId,
        Long agentId,
        Long walletId,
        int retryCount,
        String failureReason,
        List<HistoryEntry> history) {

    public record HistoryEntry(
            PaymentStatus from,
            PaymentStatus to,
            String reason,
            LocalDateTime at) {
    }

    public static PaymentDetails from(Payment payment) {

        List<HistoryEntry> history = payment.getEvents().stream()
                .map(event -> new HistoryEntry(
                        event.getFromState(),
                        event.getToState(),
                        event.getReason(),
                        event.getCreatedAt()))
                .toList();

        return new PaymentDetails(
                PaymentView.from(payment),
                payment.getCustomerId(),
                payment.getAgentId(),
                payment.getWalletId(),
                payment.getRetryCount(),
                payment.getFailureReason(),
                history);
    }
}
