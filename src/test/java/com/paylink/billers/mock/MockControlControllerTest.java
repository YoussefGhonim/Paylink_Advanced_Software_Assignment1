package com.paylink.billers.mock;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockControlControllerTest {

    private final MockSettings electroCo = new MockSettings(Duration.ofMillis(100), Duration.ofMillis(500));
    private final MockControlController controller =
            new MockControlController(new MockBillerSettings(Map.of("ELECTROCO", electroCo)));

    @Test
    void shouldMakeBillerSlowAndKeepOtherSettings() {

        controller.change("ELECTROCO", new MockControlRequest(12000L, 12000L, null, null));

        assertEquals(Duration.ofSeconds(12), electroCo.nextDelay());
    }

    @Test
    void shouldSwitchRefusalsOn() {

        MockControlView view = controller.change("ELECTROCO", new MockControlRequest(null, null, true, null))
                .getBody();

        assertTrue(view.refuseAll());
        assertEquals(100L, view.minDelayMillis());
    }

    @Test
    void shouldAnswerNotFoundForUnknownBiller() {

        assertEquals(HttpStatus.NOT_FOUND, controller.current("NOBODY").getStatusCode());
    }
}
