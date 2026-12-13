package com.paylink.reconciliation.infrastructure;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ set-up for Reconciliation (only when paylink.events.mode=rabbit): its own queue on the
 * shared paylink.events exchange (declared by the Notifications module), with a dead-letter queue.
 */
@Configuration
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class ReconciliationRabbitConfiguration {

    public static final String EXCHANGE = "paylink.events";
    public static final String SETTLEMENT_QUEUE = "paylink.reconciliation.settlement-files";
    public static final String SETTLEMENT_DLQ = "paylink.reconciliation.settlement-files.dlq";
    public static final String SETTLEMENT_ROUTING_KEY = "settlement.received";

    @Bean
    public Queue settlementQueue() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Bean
    public Queue settlementDeadLetterQueue() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Bean
    public Binding settlementBinding() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
