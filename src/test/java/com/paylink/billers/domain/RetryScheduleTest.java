package com.paylink.billers.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RetryScheduleTest {

    private final RetrySchedule brief = RetrySchedule.BRIEF;

    @Test
    void shouldAskFirstOneMinuteAfterPaymentBecameUnknown() {

        assertEquals(Duration.ofMinutes(1), brief.firstWait());
        assertEquals(3, brief.maxAttempts());
    }

    @Test
    void shouldWaitFiveThenFifteenMinutesBetweenQuestions() {

        assertEquals(Optional.of(Duration.ofMinutes(5)), brief.waitAfter(1));
        assertEquals(Optional.of(Duration.ofMinutes(15)), brief.waitAfter(2));
    }

    @Test
    void shouldStopAfterThirdQuestion() {

        assertEquals(Optional.empty(), brief.waitAfter(3));
    }

    @Test
    void shouldRefuseZeroWait() {

        assertThrows(IllegalArgumentException.class, () -> new RetrySchedule(List.of(Duration.ZERO)));
    }
}
