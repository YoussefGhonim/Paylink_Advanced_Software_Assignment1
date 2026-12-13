package com.paylink.billers.domain;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * When to ask a biller again about an Unknown payment (FR-13). The brief:
 * up to 3 times, after 1, 5 and 15 minutes; after that the payment waits
 * for the daily reconciliation.
 */
public class RetrySchedule {

    public static final RetrySchedule BRIEF =
            new RetrySchedule(List.of(Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15)));

    public RetrySchedule(List<Duration> waits) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** How many times a payment is asked about at most. */
    public int maxAttempts() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** How long to wait after the payment became Unknown before the first question. */
    public Duration firstWait() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** How long to wait after this many questions; empty when no question is left. */
    public Optional<Duration> waitAfter(int attemptsDone) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
