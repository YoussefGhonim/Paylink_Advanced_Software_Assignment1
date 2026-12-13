package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.PaymentMessage;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentEventNotifierTest {

    private final List<PaymentMessage> published = new ArrayList<>();

    private Payment completedPayment() {
        Payment payment = new Payment("PL-EVT-1", 5L, null, 9L, 1L, "key-1", "hash-1", "{}",
                new BigDecimal("350.00"), new BigDecimal("2.50"));
        payment.holdFunds();
        payment.sendToBiller();
        payment.complete("ELC-1");
        return payment;
    }

    @Test
    void replacesMember2sPlaceholderBecauseItIsPrimary() {
        assertTrue(PaymentEventNotifier.class.isAnnotationPresent(Primary.class));
    }

    @Test
    void publishesAnEventWithThePaymentData() {
        new PaymentEventNotifier(published::add).notifyCustomer(completedPayment());

        assertEquals(1, published.size());
        PaymentMessage event = published.get(0);
        assertEquals("PL-EVT-1", event.reference());
        assertEquals(5L, event.customerId());
        assertEquals(PaymentStatus.COMPLETED, event.status());
        assertEquals(new BigDecimal("352.50"), event.totalAmount());
    }

    @Test
    void hardCase5_aBrokenPublisherNeverReachesThePayment() {
        PaymentEventNotifier notifier = new PaymentEventNotifier(message -> {
            throw new IllegalStateException("broker is down");
        });

        assertDoesNotThrow(() -> notifier.notifyCustomer(completedPayment()));
    }

    @Test
    void insideATransactionTheEventWaitsForTheCommit() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            new PaymentEventNotifier(published::add).notifyCustomer(completedPayment());
            assertTrue(published.isEmpty());

            TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

            assertEquals(1, published.size());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
