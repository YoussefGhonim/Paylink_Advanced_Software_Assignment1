package com.paylink.reconciliation.application;

/** Port: hands a received settlement file to reconciliation, directly or through RabbitMQ. */
public interface SettlementEventPublisher {

    void publish(SettlementFileEvent event);
}
