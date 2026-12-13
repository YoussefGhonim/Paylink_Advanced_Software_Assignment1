package com.paylink.notifications.application;

import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.infrastructure.NotificationRepository;

import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sends the SMS and the push message for a payment (FR-22) and retries failed ones (FR-23).
 * TDD red: not written yet.
 */
@Service
public class NotificationService {

    public NotificationService(NotificationRepository repository, CustomerContacts contacts,
                               List<MessageSender> senderList) {
        // fields come in the green step
    }

    public List<Notification> notifyPayment(PaymentMessage payment) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public int retryPending() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
