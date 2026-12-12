package com.paylink.payments.application;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;

/**
 * What the caller gets back after paying (or repeating the same request).
 */
public record PaymentResult(
        String reference,
        PaymentStatus status,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String message) {

    public static PaymentResult from(Payment payment) {

        String message = switch (payment.getStatus()) {
            case COMPLETED -> "Payment completed";
            case SENT_TO_BILLER, UNKNOWN, FUNDS_HELD, INITIATED ->
                    "Your payment is being processed";
            case REJECTED, FAILED, REFUNDED -> payment.getFailureReason();
        };

        return new PaymentResult(
                payment.getReference(),
                payment.getStatus(),
                payment.getBillAmount(),
                payment.getFeeAmount(),
                payment.getTotalAmount(),
                message);
    }
}
