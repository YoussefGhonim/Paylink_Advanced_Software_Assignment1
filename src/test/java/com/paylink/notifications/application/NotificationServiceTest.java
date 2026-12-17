package com.paylink.notifications.application;

import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.domain.NotificationStatus;
import com.paylink.notifications.infrastructure.FakeMessageSender;
import com.paylink.notifications.infrastructure.NotificationRepository;
import com.paylink.payments.domain.PaymentStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationServiceTest {

    private static final Long CUSTOMER = 5L;
    private static final String PHONE = "01011112222";

    private final InMemoryNotificationRepository rows = new InMemoryNotificationRepository();
    private final FakeMessageSender sms = new FakeMessageSender(NotificationChannel.SMS);
    private final FakeMessageSender push = new FakeMessageSender(NotificationChannel.PUSH);
    private NotificationService service;

    @BeforeEach
    void setUp() {
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.save(any(Notification.class)))
                .thenAnswer(call -> rows.save(call.getArgument(0)));
        when(repository.existsByPaymentIdAndTemplateCode(anyLong(), anyString()))
                .thenAnswer(call -> rows.exists(call.getArgument(0), call.getArgument(1)));
        when(repository.findByStatusOrderByIdAsc(any(NotificationStatus.class)))
                .thenAnswer(call -> rows.withStatus(call.getArgument(0)));

        CustomerContacts contacts = userId -> CUSTOMER.equals(userId) ? Optional.of(PHONE) : Optional.empty();
        service = new NotificationService(repository, contacts, List.of(sms, push));
    }

    private PaymentMessage payment(PaymentStatus status, String reason) {
        return new PaymentMessage(100L, "PL-100", CUSTOMER, status, new BigDecimal("352.50"), reason);
    }

    @Test
    void completedPaymentSendsOneSmsAndOnePush() {
        List<Notification> sent = service.notifyPayment(payment(PaymentStatus.COMPLETED, null));

        assertEquals(2, sent.size());
        assertEquals(NotificationChannel.SMS, sent.get(0).getChannel());
        assertEquals(NotificationChannel.PUSH, sent.get(1).getChannel());
        assertTrue(sent.stream().allMatch(n -> n.getStatus() == NotificationStatus.SENT));
        assertTrue(sms.sentMessages().get(0).startsWith(PHONE + ": "));
        assertTrue(push.sentMessages().get(0).startsWith("user-5: "));
    }

    @Test
    void hardCase3_failedPaymentSmsHasTheReason() {
        service.notifyPayment(payment(PaymentStatus.FAILED, "AquaCo refused: amount above the bill"));

        assertEquals(1, sms.sentMessages().size());
        assertTrue(sms.sentMessages().get(0).contains("AquaCo refused: amount above the bill"));
    }

    @Test
    void statusWithNoTemplateSendsNothing() {
        List<Notification> sent = service.notifyPayment(payment(PaymentStatus.SENT_TO_BILLER, null));

        assertTrue(sent.isEmpty());
        assertTrue(rows.all().isEmpty());
    }

    @Test
    void sameEventTwiceSendsTheMessagesOnce() {
        service.notifyPayment(payment(PaymentStatus.COMPLETED, null));

        List<Notification> second = service.notifyPayment(payment(PaymentStatus.COMPLETED, null));

        assertTrue(second.isEmpty());
        assertEquals(2, rows.all().size());
        assertEquals(1, sms.sentMessages().size());
    }

    @Test
    void hardCase5_smsProviderDownDoesNotThrowAndPushStillGoes() {
        sms.setDown(true);

        List<Notification> sent = assertDoesNotThrow(
                () -> service.notifyPayment(payment(PaymentStatus.COMPLETED, null)));

        assertEquals(NotificationStatus.PENDING, sent.get(0).getStatus());
        assertEquals(1, sent.get(0).getAttempts());
        assertEquals("SMS provider is down", sent.get(0).getLastError());
        assertEquals(NotificationStatus.SENT, sent.get(1).getStatus());
    }

    @Test
    void hardCase5_smsIsRetriedThreeTimesThenMarkedUndelivered() {
        sms.setDown(true);
        Notification smsRow = service.notifyPayment(payment(PaymentStatus.COMPLETED, null)).get(0);

        service.retryPending();
        service.retryPending();
        assertEquals(NotificationStatus.PENDING, smsRow.getStatus());
        service.retryPending();

        assertEquals(NotificationStatus.UNDELIVERED, smsRow.getStatus());
        assertEquals(4, smsRow.getAttempts());
        assertEquals(0, service.retryPending());
    }

    @Test
    void retrySendsTheMessageWhenTheProviderIsBack() {
        sms.setDown(true);
        Notification smsRow = service.notifyPayment(payment(PaymentStatus.COMPLETED, null)).get(0);
        sms.setDown(false);

        int retried = service.retryPending();

        assertEquals(1, retried);
        assertEquals(NotificationStatus.SENT, smsRow.getStatus());
        assertEquals(2, smsRow.getAttempts());
        assertEquals(1, sms.sentMessages().size());
    }

    @Test
    void customerWithoutPhoneGetsAFailedSmsButStillThePush() {
        PaymentMessage noPhone = new PaymentMessage(101L, "PL-101", 99L, PaymentStatus.COMPLETED,
                BigDecimal.TEN, null);

        List<Notification> sent = service.notifyPayment(noPhone);

        assertEquals(NotificationStatus.PENDING, sent.get(0).getStatus());
        assertEquals("Customer has no phone number", sent.get(0).getLastError());
        assertEquals(NotificationStatus.SENT, sent.get(1).getStatus());
    }

    @Test
    void channelWithoutProviderIsRecordedAsAFailure() {
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));
        NotificationService onlySms = new NotificationService(repository, userId -> Optional.of(PHONE),
                List.of(sms));

        List<Notification> sent = onlySms.notifyPayment(payment(PaymentStatus.COMPLETED, null));

        assertEquals("No provider for PUSH", sent.get(1).getLastError());
    }
}
