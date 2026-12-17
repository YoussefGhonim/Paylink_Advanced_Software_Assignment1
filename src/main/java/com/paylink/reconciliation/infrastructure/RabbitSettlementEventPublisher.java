package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.application.SettlementEventPublisher;
import com.paylink.reconciliation.application.SettlementFileEvent;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** With the broker: the "settlement file received" event goes to the paylink.events exchange. */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class RabbitSettlementEventPublisher implements SettlementEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public RabbitSettlementEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publish(SettlementFileEvent event) {
        rabbitTemplate.convertAndSend(ReconciliationRabbitConfiguration.EXCHANGE,
                ReconciliationRabbitConfiguration.SETTLEMENT_ROUTING_KEY, event);
    }
}
