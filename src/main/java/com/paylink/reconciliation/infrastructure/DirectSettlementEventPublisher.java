package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementEventPublisher;
import com.paylink.reconciliation.application.SettlementFileEvent;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Without a broker (default, tests): the file is reconciled at once by a method call. */
@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "direct", matchIfMissing = true)
public class DirectSettlementEventPublisher implements SettlementEventPublisher {

    private final ReconciliationService reconciliationService;

    public DirectSettlementEventPublisher(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @Override
    public void publish(SettlementFileEvent event) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
