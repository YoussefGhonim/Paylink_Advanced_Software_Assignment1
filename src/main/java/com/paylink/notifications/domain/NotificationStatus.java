package com.paylink.notifications.domain;

/** ERD: PENDING (not sent yet or waiting for a retry), SENT, UNDELIVERED (gave up). */
public enum NotificationStatus {
    PENDING,
    SENT,
    UNDELIVERED
}
