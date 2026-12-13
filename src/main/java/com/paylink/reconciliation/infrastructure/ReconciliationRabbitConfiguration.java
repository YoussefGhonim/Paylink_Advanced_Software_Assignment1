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
        return QueueBuilder.durable(SETTLEMENT_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(SETTLEMENT_DLQ)
                .build();
    }

    @Bean
    public Queue settlementDeadLetterQueue() {
        return QueueBuilder.durable(SETTLEMENT_DLQ).build();
    }

    @Bean
    public Binding settlementBinding() {
        return BindingBuilder.bind(settlementQueue()).to(new TopicExchange(EXCHANGE)).with(SETTLEMENT_ROUTING_KEY);
    }
}
