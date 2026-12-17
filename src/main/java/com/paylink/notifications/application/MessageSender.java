package com.paylink.notifications.application;

import com.paylink.notifications.domain.NotificationChannel;

/**
 * Port to an SMS or push provider. A provider that is down throws an exception.
 * The fake providers in infrastructure implement it.
 */
public interface MessageSender {

    NotificationChannel channel();

    void send(String to, String text);
}
