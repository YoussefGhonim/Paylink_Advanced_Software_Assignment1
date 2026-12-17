package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.NotificationService;
import com.paylink.notifications.application.PaymentMessage;
import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DirectPaymentEventPublisherTest {

    @Test
    void handsTheEventStraightToTheNotificationService() {
        NotificationService service = mock(NotificationService.class);
        PaymentMessage event = new PaymentMessage(1L, "PL-1", 5L, PaymentStatus.FAILED, BigDecimal.TEN, "refused");

        new DirectPaymentEventPublisher(service).publish(event);

        verify(service).notifyPayment(event);
    }
}
