package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.NotificationService;
import com.paylink.notifications.application.PaymentEventPublisher;
import com.paylink.notifications.application.PaymentMessage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Without a broker (the default, and in tests): the event is handled at once by a method call. */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "direct", matchIfMissing = true)
public class DirectPaymentEventPublisher implements PaymentEventPublisher {

    private final NotificationService notificationService;

    public DirectPaymentEventPublisher(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void publish(PaymentMessage message) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
