package com.paylink.notifications.application;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;

/**
 * What the Notifications module needs to know about a payment.
 * It is a plain record (not the Payment entity), so it can later travel as a RabbitMQ event.
 */
public record PaymentMessage(Long paymentId, String reference, Long customerId,
                             PaymentStatus status, BigDecimal totalAmount, String failureReason) {

    public static PaymentMessage from(Payment payment) {
        return new PaymentMessage(payment.getId(), payment.getReference(), payment.getCustomerId(),
                payment.getStatus(), payment.getTotalAmount(), payment.getFailureReason());
    }
}
