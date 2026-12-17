package com.paylink.notifications.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationTest {

    private Notification newSms() {
        return new Notification(10L, 5L, NotificationChannel.SMS, "PAYMENT_COMPLETED", "hello");
    }

    @Test
    void newNotificationIsPendingWithNoAttempts() {
        Notification notification = newSms();

        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertEquals(0, notification.getAttempts());
        assertTrue(notification.isPending());
        assertEquals(10L, notification.getPaymentId());
        assertEquals(5L, notification.getUserId());
        assertEquals(NotificationChannel.SMS, notification.getChannel());
        assertEquals("PAYMENT_COMPLETED", notification.getTemplateCode());
        assertEquals("hello", notification.getMessage());
    }

    @Test
    void markSentCountsTheAttempt() {
        Notification notification = newSms();

        notification.markSent();

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(1, notification.getAttempts());
        assertFalse(notification.isPending());
    }

    @Test
    void firstFailureKeepsItPendingForARetry() {
        Notification notification = newSms();

        notification.recordFailure("provider down");

        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertEquals(1, notification.getAttempts());
        assertEquals("provider down", notification.getLastError());
    }

    @Test
    void firstTryPlusThreeRetriesFailingMakesItUndelivered() {
        Notification notification = newSms();

        notification.recordFailure("down");
        notification.recordFailure("down");
        notification.recordFailure("down");
        assertEquals(NotificationStatus.PENDING, notification.getStatus());

        notification.recordFailure("down");

        assertEquals(NotificationStatus.UNDELIVERED, notification.getStatus());
        assertEquals(4, notification.getAttempts());
    }

    @Test
    void successOnALaterRetryClearsTheError() {
        Notification notification = newSms();
        notification.recordFailure("down");

        notification.markSent();

        assertEquals(NotificationStatus.SENT, notification.getStatus());
        assertEquals(2, notification.getAttempts());
        assertNull(notification.getLastError());
    }

    @Test
    void sentOrUndeliveredNotificationCannotBeTriedAgain() {
        Notification sent = newSms();
        sent.markSent();
        Notification undelivered = newSms();
        for (int i = 0; i <= Notification.MAX_RETRIES; i++) {
            undelivered.recordFailure("down");
        }

        assertThrows(IllegalStateException.class, sent::markSent);
        assertThrows(IllegalStateException.class, () -> undelivered.recordFailure("down"));
    }
}
