package com.paylink.notifications.application;

import com.paylink.notifications.domain.MessageTemplates;
import com.paylink.notifications.domain.MessageText;
import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.domain.NotificationStatus;
import com.paylink.notifications.infrastructure.NotificationRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Sends the SMS and the push message for a payment (FR-22) and retries failed ones (FR-23).
 * It never throws because of a provider problem: a failed message is saved and retried later,
 * so the payment is never affected (hard case 5).
 */
@Service
public class NotificationService {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);

    /** FR-22: every payment message goes by SMS and by push. */
    private static final List<NotificationChannel> PAYMENT_CHANNELS =
            List.of(NotificationChannel.SMS, NotificationChannel.PUSH);

    private final NotificationRepository repository;
    private final CustomerContacts contacts;
    private final Map<NotificationChannel, MessageSender> senders = new EnumMap<>(NotificationChannel.class);

    public NotificationService(NotificationRepository repository, CustomerContacts contacts,
                               List<MessageSender> senderList) {
        this.repository = repository;
        this.contacts = contacts;
        for (MessageSender sender : senderList) {
            senders.put(sender.channel(), sender);
        }
    }

    /**
     * Creates and sends the messages for this payment status. Returns the saved notifications.
     * It runs in its own transaction, so a notification problem can never roll back a payment.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public List<Notification> notifyPayment(PaymentMessage payment) {
        Optional<MessageText> text = MessageTemplates.forPayment(payment.status(), payment.reference(),
                payment.totalAmount(), payment.failureReason());
        if (text.isEmpty()) {
            return List.of();
        }
        if (repository.existsByPaymentIdAndTemplateCode(payment.paymentId(), text.get().templateCode())) {
            // The same event came twice (for example RabbitMQ delivered it again): do not send twice
            LOG.info("Notification {} for payment {} already exists, ignored",
                    text.get().templateCode(), payment.reference());
            return List.of();
        }
        List<Notification> created = new ArrayList<>();
        for (NotificationChannel channel : PAYMENT_CHANNELS) {
            Notification notification = repository.save(new Notification(payment.paymentId(),
                    payment.customerId(), channel, text.get().templateCode(), text.get().text()));
            trySend(notification);
            created.add(notification);
        }
        return created;
    }

    /** Tries every waiting message once more. The retry job calls it every minute. */
    @Transactional
    public int retryPending() {
        List<Notification> waiting = repository.findByStatusOrderByIdAsc(NotificationStatus.PENDING);
        waiting.forEach(this::trySend);
        return waiting.size();
    }

    /** One attempt: SENT on success, otherwise the failure is counted (and maybe UNDELIVERED). */
    private void trySend(Notification notification) {
        try {
            senderFor(notification.getChannel()).send(recipientOf(notification), notification.getMessage());
            notification.markSent();
        } catch (RuntimeException e) {
            notification.recordFailure(e.getMessage());
            LOG.warn("{} for payment {} failed (attempt {}): {}", notification.getChannel(),
                    notification.getPaymentId(), notification.getAttempts(), e.getMessage());
        }
        repository.save(notification);
    }

    private MessageSender senderFor(NotificationChannel channel) {
        MessageSender sender = senders.get(channel);
        if (sender == null) {
            throw new IllegalStateException("No provider for " + channel);
        }
        return sender;
    }

    private String recipientOf(Notification notification) {
        if (notification.getChannel() == NotificationChannel.SMS) {
            return contacts.phoneOf(notification.getUserId())
                    .orElseThrow(() -> new IllegalStateException("Customer has no phone number"));
        }
        // A push message goes to the customer's app, which is identified by the user id
        return "user-" + notification.getUserId();
    }
}
