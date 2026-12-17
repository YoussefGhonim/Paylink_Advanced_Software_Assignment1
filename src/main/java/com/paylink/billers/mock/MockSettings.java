package com.paylink.billers.mock;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

/**
 * How one fake biller behaves right now. A tester changes it at runtime
 * (MockControlController) to act out the hard cases of the brief: a biller
 * that answers too late, refuses every payment, or calls back twice.
 */
public class MockSettings {

    private volatile Duration minDelay;
    private volatile Duration maxDelay;
    private volatile boolean refuseAll;
    private volatile boolean duplicateCallbacks;

    public MockSettings(Duration minDelay, Duration maxDelay) {
        setDelay(minDelay, maxDelay);
    }

    /** Wait between min and max before answering (AquaCo normally takes 2 to 4 seconds). */
    public final void setDelay(Duration min, Duration max) {

        if (min == null || max == null || min.isNegative() || max.compareTo(min) < 0) {
            throw new IllegalArgumentException("Delay must be zero or more and max cannot be below min");
        }

        this.minDelay = min;
        this.maxDelay = max;
    }

    /** One delay for this answer, picked between min and max. */
    public Duration nextDelay() {

        long min = minDelay.toMillis();
        long max = maxDelay.toMillis();

        return Duration.ofMillis(min == max ? min : ThreadLocalRandom.current().nextLong(min, max + 1));
    }

    public Duration getMinDelay() {
        return minDelay;
    }

    public Duration getMaxDelay() {
        return maxDelay;
    }

    public boolean isRefuseAll() {
        return refuseAll;
    }

    public void setRefuseAll(boolean refuseAll) {
        this.refuseAll = refuseAll;
    }

    public boolean isDuplicateCallbacks() {
        return duplicateCallbacks;
    }

    public void setDuplicateCallbacks(boolean duplicateCallbacks) {
        this.duplicateCallbacks = duplicateCallbacks;
    }
}
