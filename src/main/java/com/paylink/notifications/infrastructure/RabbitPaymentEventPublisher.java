package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.PaymentEventPublisher;
import com.paylink.notifications.application.PaymentMessage;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Locale;

/** With the broker: the event goes to the paylink.events exchange, e.g. key "payment.completed". */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class RabbitPaymentEventPublisher implements PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitPaymentEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(PaymentMessage message) {
        rabbitTemplate.convertAndSend(RabbitEventsConfiguration.EXCHANGE, routingKeyFor(message), message);
    }

    static String routingKeyFor(PaymentMessage message) {
        return "payment." + message.status().name().toLowerCase(Locale.ROOT);
    }
}
