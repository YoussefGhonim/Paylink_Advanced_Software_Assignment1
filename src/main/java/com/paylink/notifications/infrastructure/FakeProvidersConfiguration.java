package com.paylink.notifications.infrastructure;

import com.paylink.notifications.domain.NotificationChannel;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The fake SMS and push providers used by the running application. */
@Configuration
public class FakeProvidersConfiguration {

    @Bean
    public FakeMessageSender fakeSmsSender() {
        return new FakeMessageSender(NotificationChannel.SMS);
    }

    @Bean
    public FakeMessageSender fakePushSender() {
        return new FakeMessageSender(NotificationChannel.PUSH);
    }
}
