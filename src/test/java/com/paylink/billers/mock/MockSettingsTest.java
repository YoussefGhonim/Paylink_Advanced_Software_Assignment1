package com.paylink.billers.mock;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockSettingsTest {

    @Test
    void shouldPickDelayBetweenMinAndMax() {

        MockSettings aquaCo = new MockSettings(Duration.ofSeconds(2), Duration.ofSeconds(4));

        for (int i = 0; i < 50; i++) {
            Duration delay = aquaCo.nextDelay();
            assertTrue(delay.compareTo(Duration.ofSeconds(2)) >= 0 && delay.compareTo(Duration.ofSeconds(4)) <= 0);
        }
    }

    @Test
    void shouldUseExactDelayWhenMinEqualsMax() {

        MockSettings electroCo = new MockSettings(Duration.ofSeconds(12), Duration.ofSeconds(12));

        assertEquals(Duration.ofSeconds(12), electroCo.nextDelay());
    }

    @Test
    void shouldRejectMaxBelowMin() {

        MockSettings settings = new MockSettings(Duration.ZERO, Duration.ZERO);

        assertThrows(IllegalArgumentException.class, () ->
                settings.setDelay(Duration.ofSeconds(4), Duration.ofSeconds(2)));
    }
}
