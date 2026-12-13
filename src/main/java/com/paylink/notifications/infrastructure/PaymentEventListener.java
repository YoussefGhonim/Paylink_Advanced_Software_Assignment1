package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.NotificationService;
import com.paylink.notifications.application.PaymentMessage;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** The observer on the broker side: every payment event becomes SMS and push messages. */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class PaymentEventListener {

    private final NotificationService notificationService;

    public PaymentEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @RabbitListener(queues = RabbitEventsConfiguration.NOTIFICATION_QUEUE)
    public void onPaymentEvent(PaymentMessage message) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
