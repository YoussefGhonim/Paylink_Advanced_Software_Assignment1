package com.paylink.notifications.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.domain.NotificationStatus;
import com.paylink.notifications.infrastructure.NotificationRepository;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.infrastructure.PaymentRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Runs against PostgreSQL: checks that the V30 migration and the Notification entity match. */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class NotificationPersistenceIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private EntityManager entityManager;

    private Long customerId;
    private Long paymentId;

    @BeforeEach
    void setUp() {
        UserAccount customer = accountService.registerCustomer(
                "Notification Integration Customer", "01099999971", "30301011234571", "TestPass123");
        customerId = customer.getId();
        Long walletId = walletRepository.findByUserId(customerId).orElseThrow().getId();
        Payment payment = new Payment("PL-NOTE-IT-1", customerId, null, walletId, 1L,
                "note-it-key-1", "hash-note-it-1", "{\"meter\":\"123\"}",
                new BigDecimal("350.00"), new BigDecimal("2.50"));
        paymentId = paymentRepository.save(payment).getId();
        flushAndClear();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void savesAndReloadsANotificationWithItsRetryState() {
        Notification sms = new Notification(paymentId, customerId, NotificationChannel.SMS,
                "PAYMENT_COMPLETED", "PayLink: your payment was completed.");
        sms.recordFailure("SMS provider is down");
        Long id = notificationRepository.save(sms).getId();
        flushAndClear();

        Notification reloaded = notificationRepository.findById(id).orElseThrow();

        assertEquals(NotificationStatus.PENDING, reloaded.getStatus());
        assertEquals(1, reloaded.getAttempts());
        assertEquals("SMS provider is down", reloaded.getLastError());
        assertEquals(NotificationChannel.SMS, reloaded.getChannel());
        assertTrue(notificationRepository.existsByPaymentIdAndTemplateCode(paymentId, "PAYMENT_COMPLETED"));
    }

    @Test
    void findsOnlyPendingNotificationsForTheRetryJob() {
        Notification pending = new Notification(paymentId, customerId, NotificationChannel.SMS,
                "PAYMENT_COMPLETED", "text");
        Notification sent = new Notification(paymentId, customerId, NotificationChannel.PUSH,
                "PAYMENT_COMPLETED", "text");
        sent.markSent();
        notificationRepository.save(pending);
        notificationRepository.save(sent);
        flushAndClear();

        List<Notification> waiting = notificationRepository.findByStatusOrderByIdAsc(NotificationStatus.PENDING);

        assertTrue(waiting.stream().anyMatch(n -> n.getPaymentId().equals(paymentId)
                && n.getChannel() == NotificationChannel.SMS));
        assertEquals(2, notificationRepository.findByPaymentIdOrderByIdAsc(paymentId).size());
    }

    @Test
    void theSameMessageForThePaymentAndChannelIsStoredOnlyOnce() {
        notificationRepository.save(new Notification(paymentId, customerId, NotificationChannel.SMS,
                "PAYMENT_COMPLETED", "text"));
        flushAndClear();

        assertThrows(DataIntegrityViolationException.class, () -> notificationRepository.saveAndFlush(
                new Notification(paymentId, customerId, NotificationChannel.SMS, "PAYMENT_COMPLETED", "text")));
    }
}
