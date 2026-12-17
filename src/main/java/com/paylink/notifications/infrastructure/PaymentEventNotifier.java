package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.PaymentEventPublisher;
import com.paylink.notifications.application.PaymentMessage;
import com.paylink.payments.application.port.PaymentNotifier;
import com.paylink.payments.domain.Payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Member 4's PaymentNotifier (replaces Member 2's LoggingPaymentNotifier, so it is @Primary).
 * Observer pattern: Payments only announces "this payment changed"; it does not know who listens.
 * The event is published after the payment's transaction commits, so a listener never sees
 * a payment that was later rolled back. Any problem is logged and never reaches the payment.
 */
@Primary
@Component
public class PaymentEventNotifier implements PaymentNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentEventNotifier.class);

    private final PaymentEventPublisher publisher;

    public PaymentEventNotifier(PaymentEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void notifyCustomer(Payment payment) {
        PaymentMessage message = PaymentMessage.from(payment);
        runAfterCommit(() -> publishSafely(message));
    }

    /** Runs the action when the current transaction commits, or at once if there is no transaction. */
    private static void runAfterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    private void publishSafely(PaymentMessage message) {
        try {
            publisher.publish(message);
        } catch (RuntimeException e) {
            // hard case 5: a notification problem must never change the payment
            LOG.warn("Could not publish the event for payment {}: {}", message.reference(), e.getMessage());
        }
    }
}
