package com.paylink.notifications.application;

import com.paylink.notifications.domain.NotificationChannel;

/** Whether a fake provider is working or switched down. */
public record ProviderState(NotificationChannel channel, boolean down) {
}
