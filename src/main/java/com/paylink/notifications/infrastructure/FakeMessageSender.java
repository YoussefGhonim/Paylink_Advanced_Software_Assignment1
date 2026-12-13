package com.paylink.notifications.infrastructure;

import com.paylink.notifications.application.MessageSender;
import com.paylink.notifications.domain.NotificationChannel;

import java.util.List;

/** A pretend SMS / push provider that can be switched "down". TDD red: not written yet. */
public class FakeMessageSender implements MessageSender {

    private final NotificationChannel channel;

    public FakeMessageSender(NotificationChannel channel) {
        this.channel = channel;
    }

    @Override
    public NotificationChannel channel() {
        return channel;
    }

    @Override
    public void send(String to, String text) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void setDown(boolean down) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isDown() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public List<String> sentMessages() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
