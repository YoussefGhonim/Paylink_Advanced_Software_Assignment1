package com.paylink.notifications.api;

/** Body of PUT /api/admin/notification-providers/{channel}, e.g. {"down": true}. */
public record ProviderSwitchRequest(boolean down) {
}
