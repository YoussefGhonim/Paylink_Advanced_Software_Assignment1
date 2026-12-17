package com.paylink.notifications.application;

/**
 * Port: sends a "payment status changed" event to whoever listens.
 * Two adapters: direct (a plain method call, used in tests and without a broker)
 * and RabbitMQ (the event goes through the broker; paylink.events.mode=rabbit).
 */
public interface PaymentEventPublisher {

    void publish(PaymentMessage message);
}
