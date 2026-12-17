package com.paylink.notifications.application;

import com.paylink.audit.application.AuditService;
import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.infrastructure.FakeMessageSender;
import com.paylink.notifications.infrastructure.NotificationRepository;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationAdminServiceTest {

    private final FakeMessageSender sms = new FakeMessageSender(NotificationChannel.SMS);
    private final FakeMessageSender push = new FakeMessageSender(NotificationChannel.PUSH);
    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final NotificationAdminService service =
            new NotificationAdminService(List.of(sms, push), repository, audit);

    @Test
    void adminCanSwitchTheSmsProviderDownAndItIsAudited() {
        ProviderState state = service.switchProvider(77L, NotificationChannel.SMS, true);

        assertTrue(state.down());
        assertTrue(sms.isDown());
        verify(audit).recordAction(77L, "SWITCH_NOTIFICATION_PROVIDER", "NOTIFICATION_PROVIDER", 0L,
                "Notification provider switched by admin",
                "{\"channel\":\"SMS\",\"down\":false}", "{\"channel\":\"SMS\",\"down\":true}");
    }

    @Test
    void switchingAChannelWithoutProviderFails() {
        assertThrows(IllegalArgumentException.class,
                () -> service.switchProvider(77L, NotificationChannel.EMAIL, true));
    }

    @Test
    void listsEveryProviderWithItsState() {
        push.setDown(true);

        List<ProviderState> states = service.providers();

        assertEquals(List.of(new ProviderState(NotificationChannel.SMS, false),
                new ProviderState(NotificationChannel.PUSH, true)), states);
    }

    @Test
    void supportSeesTheMessagesOfAPayment() {
        Notification sms1 = new Notification(10L, 5L, NotificationChannel.SMS, "PAYMENT_FAILED", "failed: x");
        sms1.recordFailure("SMS provider is down");
        when(repository.findByPaymentIdOrderByIdAsc(10L)).thenReturn(List.of(sms1));

        List<NotificationView> views = service.notificationsOfPayment(10L);

        assertEquals(1, views.size());
        assertEquals("PAYMENT_FAILED", views.get(0).templateCode());
        assertEquals(1, views.get(0).attempts());
        assertEquals("SMS provider is down", views.get(0).lastError());
    }
}
