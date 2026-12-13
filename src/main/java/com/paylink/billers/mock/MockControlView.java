package com.paylink.billers.mock;

/** How a fake biller behaves right now. */
public record MockControlView(
        String billerCode,
        long minDelayMillis,
        long maxDelayMillis,
        boolean refuseAll,
        boolean duplicateCallbacks) {

    static MockControlView of(String billerCode, MockSettings settings) {

        return new MockControlView(
                billerCode,
                settings.getMinDelay().toMillis(),
                settings.getMaxDelay().toMillis(),
                settings.isRefuseAll(),
                settings.isDuplicateCallbacks());
    }
}
