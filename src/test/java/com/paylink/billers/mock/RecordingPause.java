package com.paylink.billers.mock;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** A pause for tests: it does not wait, it only remembers how long it should have waited. */
public class RecordingPause implements Pause {

    private final List<Duration> pauses = new ArrayList<>();

    @Override
    public void pause(Duration duration) {
        pauses.add(duration);
    }

    public List<Duration> pauses() {
        return pauses;
    }
}
