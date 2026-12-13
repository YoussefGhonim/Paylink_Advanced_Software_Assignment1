package com.paylink.billers.mock.topupnet;

import com.paylink.billers.mock.MockSettings;
import com.paylink.billers.signing.HmacSigner;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopUpNetCallbackSenderTest {

    private static final String CALLBACK = "http://localhost:8080/api/callbacks/topupnet";
    private static final Instant START = Instant.parse("2026-12-15T10:00:00Z");

    private final HmacSigner signer = new HmacSigner("shared-secret");
    private final List<String[]> posted = new ArrayList<>();

    private MockSettings settings;
    private MovableClock clock;
    private TopUpNetSimulator topUpNet;
    private TopUpNetCallbackSender sender;

    @BeforeEach
    void setUp() {

        settings = new MockSettings(Duration.ZERO, Duration.ZERO);
        clock = new MovableClock(START);
        topUpNet = new TopUpNetSimulator(settings, clock);

        sender = new TopUpNetCallbackSender(topUpNet,
                (url, body, signature) -> posted.add(new String[] {url, body, signature}),
                signer, Duration.ofSeconds(30));

        topUpNet.accept(new TopUpRequest("01012345678", new BigDecimal("50.00"), "PL-1", CALLBACK));
    }

    @Test
    void shouldWaitBeforeCallingBack() {

        clock.now = START.plusSeconds(10);
        sender.sendDueCallbacks();

        assertEquals(0, posted.size());
    }

    @Test
    void shouldCallBackWithSignedResultAfterDelay() {

        clock.now = START.plusSeconds(30);
        sender.sendDueCallbacks();

        assertEquals(1, posted.size());
        assertEquals(CALLBACK, posted.get(0)[0]);
        assertTrue(posted.get(0)[1].contains("\"status\":\"SUCCESS\""));
        assertTrue(signer.matches(posted.get(0)[1], posted.get(0)[2]));
    }

    @Test
    void shouldCallBackTwiceWhenTesterAsksForDuplicates() {

        settings.setDuplicateCallbacks(true);

        assertEquals(2, sender.completeNow("PL-1"));
        assertEquals(posted.get(0)[1], posted.get(1)[1]);
    }

    /** A clock the test can move forward. */
    private static final class MovableClock extends Clock {

        private Instant now;

        MovableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneId.of("UTC");
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
