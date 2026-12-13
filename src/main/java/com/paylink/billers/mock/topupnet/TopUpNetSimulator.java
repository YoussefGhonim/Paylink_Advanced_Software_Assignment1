package com.paylink.billers.mock.topupnet;

import com.paylink.billers.mock.MockSettings;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * A fake TopUpNet (brief 2.4): it only says "accepted" at first and
 * reports the real result later by calling PayLink's callback URL. With
 * duplicate callbacks switched on it reports the same result twice
 * (hard case #6).
 */
public class TopUpNetSimulator {

    private static final Pattern PHONE_FORMAT = Pattern.compile("01[0-9]{9}");

    private final MockSettings settings;
    private final Map<String, TopUpStatus> topUpsByReference = new ConcurrentHashMap<>();
    private final Map<String, String> callbackUrls = new ConcurrentHashMap<>();
    private final AtomicLong transactionCounter = new AtomicLong(7000);

    public TopUpNetSimulator(MockSettings settings) {
        this.settings = settings;
    }

    /** Takes a recharge request. The same reference twice gets the first answer again. */
    public TopUpStatus accept(TopUpRequest request) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Finishes a recharge that is still waiting and returns the callbacks to
     * send: none if it was already finished, two if duplicates are switched on.
     */
    public List<TopUpCallback> complete(String reference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Recharges that are still waiting for their result. */
    public List<String> waitingReferences() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Status check by PayLink's reference (used to re-query Unknown payments). */
    public Optional<TopUpStatus> findTopUp(String reference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
