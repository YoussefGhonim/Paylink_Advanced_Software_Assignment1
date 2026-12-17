package com.paylink.notifications.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Retries waiting SMS and push messages, every minute by default (FR-23). */
@Component
public class NotificationRetryJob {

    private final NotificationService notificationService;

    public NotificationRetryJob(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelayString = "${paylink.notifications.retry-every:PT1M}")
    public void run() {
        notificationService.retryPending();
    }
}
