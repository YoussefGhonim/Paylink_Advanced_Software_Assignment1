package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.MessageSender;
import com.paylink.notifications.domain.NotificationChannel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * A pretend provider for demos and tests. It can be switched "down" to simulate an outage
 * (hard case 5). Messages it accepts are kept in memory and written to the log.
 */
public class FakeMessageSender implements MessageSender {

    private static final Logger LOG = LoggerFactory.getLogger(FakeMessageSender.class);

    private final NotificationChannel channel;
    private final List<String> sent = new ArrayList<>();
    private volatile boolean down;

    public FakeMessageSender(NotificationChannel channel) {
        this.channel = channel;
    }

    @Override
    public NotificationChannel channel() {
        return channel;
    }

    @Override
    public synchronized void send(String to, String text) {
        if (down) {
            throw new IllegalStateException(channel + " provider is down");
        }
        sent.add(to + ": " + text);
        LOG.info("[fake {}] to {}: {}", channel, to, text);
    }

    public void setDown(boolean down) {
        this.down = down;
    }

    public boolean isDown() {
        return down;
    }

    public synchronized List<String> sentMessages() {
        return List.copyOf(sent);
    }
}
