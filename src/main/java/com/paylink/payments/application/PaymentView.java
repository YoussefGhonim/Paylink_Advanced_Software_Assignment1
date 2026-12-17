package com.paylink.payments.application;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A payment as the customer sees it (status and history screens).
 */
public record PaymentView(
        String reference,
        Long serviceId,
        PaymentStatus status,
        BigDecimal billAmount,
        BigDecimal feeAmount,
        BigDecimal totalAmount,
        String billerReference,
        String message,
        LocalDateTime createdAt) {

    public static PaymentView from(Payment payment) {
        return new PaymentView(
                payment.getReference(),
                payment.getServiceId(),
                payment.getStatus(),
                payment.getBillAmount(),
                payment.getFeeAmount(),
                payment.getTotalAmount(),
                payment.getBillerReference(),
                PaymentResult.from(payment).message(),
                payment.getCreatedAt());
    }
}
