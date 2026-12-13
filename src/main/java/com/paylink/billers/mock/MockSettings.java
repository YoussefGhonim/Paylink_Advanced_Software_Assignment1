package com.paylink.billers.mock;

import java.time.Duration;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** One delay for this answer, picked between min and max. */
    public Duration nextDelay() {
        throw new UnsupportedOperationException("Not implemented yet");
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
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public boolean isDuplicateCallbacks() {
        return duplicateCallbacks;
    }

    public void setDuplicateCallbacks(boolean duplicateCallbacks) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
