package com.paylink.billers.mock;

import java.time.Duration;

/**
 * Makes a fake biller wait before it answers, like a slow real company.
 * Tests use a pause that only records the wait, so they stay fast.
 */
@FunctionalInterface
public interface Pause {

    void pause(Duration duration);

    /** The real pause: the thread sleeps. */
    static Pause sleeping() {

        return duration -> {
            try {
                Thread.sleep(duration.toMillis());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        };
    }
}
