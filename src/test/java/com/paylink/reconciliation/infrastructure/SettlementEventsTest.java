package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementFileEvent;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SettlementEventsTest {

    private final SettlementFileEvent event =
            new SettlementFileEvent(7L, 1L, LocalDate.of(2026, 12, 13), true, List.of());

    @Test
    void directPublisherReconcilesAtOnce() {
        ReconciliationService service = mock(ReconciliationService.class);

        new DirectSettlementEventPublisher(service).publish(event);

        verify(service).reconcile(event);
    }

    @Test
    void rabbitPublisherSendsTheEventToTheExchange() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);

        new RabbitSettlementEventPublisher(rabbit).publish(event);

        verify(rabbit).convertAndSend("paylink.events", "settlement.received", event);
    }

    @Test
    void listenerReconcilesEveryFileFromTheQueue() {
        ReconciliationService service = mock(ReconciliationService.class);

        new SettlementFileListener(service).onSettlementFile(event);

        verify(service).reconcile(event);
    }

    @Test
    void settlementQueueIsBoundToThePaylinkExchangeWithADeadLetterQueue() {
        ReconciliationRabbitConfiguration config = new ReconciliationRabbitConfiguration();

        Queue queue = config.settlementQueue();
        Binding binding = config.settlementBinding();

        assertEquals("paylink.reconciliation.settlement-files.dlq",
                queue.getArguments().get("x-dead-letter-routing-key"));
        assertEquals("paylink.reconciliation.settlement-files.dlq", config.settlementDeadLetterQueue().getName());
        assertEquals("paylink.events", binding.getExchange());
        assertEquals("settlement.received", binding.getRoutingKey());
    }
}
