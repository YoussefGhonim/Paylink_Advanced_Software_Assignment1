package com.paylink.notifications.infrastructure;

import com.paylink.notifications.domain.NotificationChannel;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FakeMessageSenderTest {

    @Test
    void workingProviderKeepsTheMessage() {
        FakeMessageSender sms = new FakeMessageSender(NotificationChannel.SMS);

        sms.send("01000000000", "hello");

        assertEquals(NotificationChannel.SMS, sms.channel());
        assertFalse(sms.isDown());
        assertEquals(1, sms.sentMessages().size());
        assertEquals("01000000000: hello", sms.sentMessages().get(0));
    }

    @Test
    void providerThatIsDownThrowsAndKeepsNothing() {
        FakeMessageSender sms = new FakeMessageSender(NotificationChannel.SMS);
        sms.setDown(true);

        assertTrue(sms.isDown());
        assertThrows(IllegalStateException.class, () -> sms.send("01000000000", "hello"));
        assertTrue(sms.sentMessages().isEmpty());
    }
}
