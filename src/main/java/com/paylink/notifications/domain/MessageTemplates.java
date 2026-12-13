package com.paylink.notifications.domain;

import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * The message templates. Each payment status that the customer must hear about has one template.
 * Statuses in the middle of the flow (Initiated, FundsHeld, SentToBiller) send nothing.
 */
public final class MessageTemplates {

    private MessageTemplates() {
    }

    public static Optional<MessageText> forPayment(PaymentStatus status, String reference,
                                                   BigDecimal totalAmount, String failureReason) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
