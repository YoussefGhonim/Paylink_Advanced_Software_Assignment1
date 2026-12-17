package com.paylink.notifications.infrastructure;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RabbitEventsConfigurationTest {

    private final RabbitEventsConfiguration config = new RabbitEventsConfiguration();

    @Test
    void notificationQueueIsDurableAndSendsBadMessagesToTheDeadLetterQueue() {
        Queue queue = config.notificationQueue();

        assertEquals("paylink.notifications.payment-events", queue.getName());
        assertTrue(queue.isDurable());
        assertEquals("paylink.notifications.payment-events.dlq",
                queue.getArguments().get("x-dead-letter-routing-key"));
    }

    @Test
    void queueReceivesEveryPaymentEvent() {
        TopicExchange exchange = config.paylinkEventsExchange();

        Binding binding = config.notificationBinding(config.notificationQueue(), exchange);

        assertEquals("paylink.events", binding.getExchange());
        assertEquals("payment.#", binding.getRoutingKey());
        assertEquals("paylink.notifications.payment-events", binding.getDestination());
    }
}
