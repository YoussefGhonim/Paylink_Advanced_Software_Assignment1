package com.paylink.notifications.application;

import org.springframework.stereotype.Component;

/** Retries waiting SMS and push messages (FR-23). TDD red: not written yet. */
@Component
public class NotificationRetryJob {

    public NotificationRetryJob(NotificationService notificationService) {
        // field comes in the green step
    }

    public void run() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
