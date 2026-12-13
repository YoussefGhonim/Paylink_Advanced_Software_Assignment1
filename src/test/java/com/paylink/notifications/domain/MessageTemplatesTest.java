package com.paylink.notifications.domain;

import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessageTemplatesTest {

    private static final BigDecimal TOTAL = new BigDecimal("352.50");

    private MessageText textFor(PaymentStatus status, String reason) {
        return MessageTemplates.forPayment(status, "PL-1", TOTAL, reason).orElseThrow();
    }

    @Test
    void completedMessageHasReferenceAndAmount() {
        MessageText text = textFor(PaymentStatus.COMPLETED, null);

        assertEquals("PAYMENT_COMPLETED", text.templateCode());
        assertTrue(text.text().contains("PL-1"));
        assertTrue(text.text().contains("352.50 EGP"));
        assertTrue(text.text().contains("completed"));
    }

    @Test
    void hardCase3_failedMessageGivesTheBillersReason() {
        MessageText text = textFor(PaymentStatus.FAILED, "AquaCo: amount is above the bill");

        assertEquals("PAYMENT_FAILED", text.templateCode());
        assertTrue(text.text().contains("failed: AquaCo: amount is above the bill"));
        assertTrue(text.text().contains("returned to your wallet"));
    }

    @Test
    void failedMessageWithoutReasonSaysSo() {
        MessageText text = textFor(PaymentStatus.FAILED, " ");

        assertTrue(text.text().contains("no reason was given"));
    }

    @Test
    void rejectedMessageGivesTheReason() {
        MessageText text = textFor(PaymentStatus.REJECTED, "Daily limit reached");

        assertEquals("PAYMENT_REJECTED", text.templateCode());
        assertTrue(text.text().contains("Daily limit reached"));
    }

    @Test
    void hardCase2_unknownMessageSaysItIsBeingProcessed() {
        MessageText text = textFor(PaymentStatus.UNKNOWN, null);

        assertEquals("PAYMENT_UNKNOWN", text.templateCode());
        assertTrue(text.text().contains("being processed"));
    }

    @Test
    void refundedMessageGivesTheAmount() {
        MessageText text = textFor(PaymentStatus.REFUNDED, null);

        assertEquals("PAYMENT_REFUNDED", text.templateCode());
        assertTrue(text.text().contains("352.50 EGP"));
    }

    @Test
    void statusesInTheMiddleOfTheFlowSendNothing() {
        assertTrue(MessageTemplates.forPayment(PaymentStatus.INITIATED, "PL-1", TOTAL, null).isEmpty());
        assertTrue(MessageTemplates.forPayment(PaymentStatus.FUNDS_HELD, "PL-1", TOTAL, null).isEmpty());
        assertTrue(MessageTemplates.forPayment(PaymentStatus.SENT_TO_BILLER, "PL-1", TOTAL, null).isEmpty());
    }
}
