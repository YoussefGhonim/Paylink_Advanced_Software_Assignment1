package com.paylink.notifications.application;

import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationStatus;

import java.util.ArrayList;
import java.util.List;

/** A tiny list that plays the database in the unit tests. */
class InMemoryNotificationRepository {

    private final List<Notification> rows = new ArrayList<>();

    Notification save(Notification notification) {
        if (!rows.contains(notification)) {
            rows.add(notification);
        }
        return notification;
    }

    boolean exists(Long paymentId, String templateCode) {
        return rows.stream().anyMatch(n -> n.getPaymentId().equals(paymentId)
                && n.getTemplateCode().equals(templateCode));
    }

    List<Notification> withStatus(NotificationStatus status) {
        return rows.stream().filter(n -> n.getStatus() == status).toList();
    }

    List<Notification> all() {
        return List.copyOf(rows);
    }
}
