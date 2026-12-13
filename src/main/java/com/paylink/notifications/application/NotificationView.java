package com.paylink.notifications.application;

import com.paylink.notifications.domain.Notification;
import com.paylink.notifications.domain.NotificationChannel;
import com.paylink.notifications.domain.NotificationStatus;

import java.time.LocalDateTime;

/** What support sees about one message. */
public record NotificationView(Long id, NotificationChannel channel, String templateCode, String message,
                               NotificationStatus status, int attempts, String lastError,
                               LocalDateTime createdAt) {

    public static NotificationView from(Notification n) {
        return new NotificationView(n.getId(), n.getChannel(), n.getTemplateCode(), n.getMessage(),
                n.getStatus(), n.getAttempts(), n.getLastError(), n.getCreatedAt());
    }
}
