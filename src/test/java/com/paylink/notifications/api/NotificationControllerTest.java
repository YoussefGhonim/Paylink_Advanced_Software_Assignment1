package com.paylink.notifications.api;

import com.paylink.audit.application.AuditService;
import com.paylink.notifications.application.NotificationAdminService;
import com.paylink.notifications.application.ProviderState;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.infrastructure.FakeMessageSender;
import com.paylink.notifications.infrastructure.NotificationRepository;
import com.paylink.payments.api.CurrentUser;
import com.paylink.payments.api.CurrentUserProvider;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;

class NotificationControllerTest {

    private final FakeMessageSender sms = new FakeMessageSender(NotificationChannel.SMS);
    private final AuditService audit = mock(AuditService.class);
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final NotificationController controller = new NotificationController(
            new NotificationAdminService(List.of(sms), mock(NotificationRepository.class), audit), users);

    @Test
    void switchesTheProviderInTheNameOfTheLoggedInAdmin() {
        Authentication authentication = mock(Authentication.class);
        when(users.current(authentication)).thenReturn(new CurrentUser(77L, "ADMIN"));

        ProviderState state = controller.switchProvider(NotificationChannel.SMS,
                new ProviderSwitchRequest(true), authentication);

        assertTrue(state.down());
        assertEquals(List.of(new ProviderState(NotificationChannel.SMS, true)), controller.providers());
        verify(audit).recordAction(eq(77L), anyString(), anyString(), eq(0L), anyString(), anyString(), anyString());
    }

    @Test
    void unknownProviderAnswersWithAnErrorMessage() {
        Map<String, String> body = controller.notFound(new IllegalArgumentException("No provider for EMAIL"));

        assertEquals("No provider for EMAIL", body.get("error"));
        assertTrue(controller.notificationsOfPayment(10L).isEmpty());
    }
}
