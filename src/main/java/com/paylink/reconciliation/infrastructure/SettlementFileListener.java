package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementFileEvent;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Reconciles every settlement file that arrives on the queue, away from the upload request. */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class SettlementFileListener {

    private final ReconciliationService reconciliationService;

    public SettlementFileListener(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @RabbitListener(queues = ReconciliationRabbitConfiguration.SETTLEMENT_QUEUE)
    public void onSettlementFile(SettlementFileEvent event) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
