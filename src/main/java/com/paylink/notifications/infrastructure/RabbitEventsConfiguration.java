package com.paylink.notifications.infrastructure;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ set-up (only when paylink.events.mode=rabbit):
 * one topic exchange for PayLink events, one queue for the Notifications module,
 * and a dead-letter queue that keeps messages the listener could not handle.
 */
@Configuration
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class RabbitEventsConfiguration {

    public static final String EXCHANGE = "paylink.events";
    public static final String NOTIFICATION_QUEUE = "paylink.notifications.payment-events";
    public static final String NOTIFICATION_DLQ = "paylink.notifications.payment-events.dlq";
    public static final String PAYMENT_ROUTING_PATTERN = "payment.#";

    @Bean
    public TopicExchange paylinkEventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(NOTIFICATION_DLQ)
                .build();
    }

    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    @Bean
    public Binding notificationBinding(Queue notificationQueue, TopicExchange paylinkEventsExchange) {
        return BindingBuilder.bind(notificationQueue).to(paylinkEventsExchange).with(PAYMENT_ROUTING_PATTERN);
    }

    /** Events travel as JSON (Jackson 3). Only our own event classes (Notifications, Reconciliation) are trusted. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter("com.paylink.notifications.application",
                "com.paylink.reconciliation.application", "com.paylink.reconciliation.domain");
    }
}
