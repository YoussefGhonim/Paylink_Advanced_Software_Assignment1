package com.paylink.payments.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * The clock used for "today" (daily limit) and "the last 60 seconds" (velocity).
 * Tests replace it with a fixed clock.
 */
@Configuration
public class PaymentConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
