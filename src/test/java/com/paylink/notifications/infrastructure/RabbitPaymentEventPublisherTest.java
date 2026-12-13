package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.PaymentMessage;
import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitPaymentEventPublisherTest {

    private PaymentMessage event(PaymentStatus status) {
        return new PaymentMessage(1L, "PL-1", 5L, status, BigDecimal.TEN, null);
    }

    @Test
    void sendsTheEventToThePaylinkExchange() {
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        PaymentMessage event = event(PaymentStatus.COMPLETED);

        new RabbitPaymentEventPublisher(rabbit).publish(event);

        verify(rabbit).convertAndSend("paylink.events", "payment.completed", event);
    }

    @Test
    void routingKeyIsMadeFromTheStatus() {
        assertEquals("payment.sent_to_biller",
                RabbitPaymentEventPublisher.routingKeyFor(event(PaymentStatus.SENT_TO_BILLER)));
        assertEquals("payment.unknown", RabbitPaymentEventPublisher.routingKeyFor(event(PaymentStatus.UNKNOWN)));
    }
}
