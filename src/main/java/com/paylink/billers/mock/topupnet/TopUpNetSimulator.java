package com.paylink.billers.mock.topupnet;

import com.paylink.billers.mock.MockSettings;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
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
    private final Clock clock;
    private final Map<String, TopUpStatus> topUpsByReference = new ConcurrentHashMap<>();
    private final Map<String, Instant> acceptedAt = new ConcurrentHashMap<>();
    private final Map<String, String> callbackUrls = new ConcurrentHashMap<>();
    private final AtomicLong transactionCounter = new AtomicLong(7000);

    public TopUpNetSimulator(MockSettings settings) {
        this(settings, Clock.systemUTC());
    }

    public TopUpNetSimulator(MockSettings settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    /** Takes a recharge request. The same reference twice gets the first answer again. */
    public TopUpStatus accept(TopUpRequest request) {

        if (request.reference() == null || request.reference().isBlank()) {
            return new TopUpStatus(null, null, TopUpStatus.REJECTED, "Reference is required");
        }

        return topUpsByReference.computeIfAbsent(request.reference(), reference -> register(request));
    }

    /**
     * Finishes a recharge that is still waiting and returns the callbacks to
     * send: none if it was already finished, two if duplicates are switched on.
     */
    public List<TopUpCallback> complete(String reference) {

        TopUpStatus current = topUpsByReference.get(reference);

        if (current == null || current.isFinal()) {
            return List.of();
        }

        String transactionId = current.transactionId();
        TopUpStatus result = settings.isRefuseAll()
                ? new TopUpStatus(reference, transactionId, TopUpStatus.FAILED, "Recharge refused by TopUpNet")
                : new TopUpStatus(reference, transactionId, TopUpStatus.SUCCESS, null);

        if (!topUpsByReference.replace(reference, current, result)) {
            return List.of();
        }

        TopUpCallback callback = new TopUpCallback(callbackUrls.get(reference), result);

        List<TopUpCallback> callbacks = new ArrayList<>();
        callbacks.add(callback);

        if (settings.isDuplicateCallbacks()) {
            callbacks.add(callback);
        }

        return callbacks;
    }

    /** Recharges accepted at least this long ago that still wait for their result. */
    public List<String> waitingLongerThan(Duration delay) {

        Instant limit = clock.instant().minus(delay);

        return waitingReferences().stream()
                .filter(reference -> !acceptedAt.getOrDefault(reference, Instant.MAX).isAfter(limit))
                .toList();
    }

    /** Recharges that are still waiting for their result. */
    public List<String> waitingReferences() {

        return topUpsByReference.values().stream()
                .filter(topUp -> TopUpStatus.ACCEPTED.equals(topUp.status()))
                .map(TopUpStatus::reference)
                .toList();
    }

    /** Status check by PayLink's reference (used to re-query Unknown payments). */
    public Optional<TopUpStatus> findTopUp(String reference) {
        return Optional.ofNullable(topUpsByReference.get(reference));
    }

    private TopUpStatus register(TopUpRequest request) {

        if (request.phoneNumber() == null || !PHONE_FORMAT.matcher(request.phoneNumber()).matches()) {
            return new TopUpStatus(request.reference(), null, TopUpStatus.REJECTED, "Invalid phone number");
        }

        if (request.amount() == null || request.amount().signum() <= 0) {
            return new TopUpStatus(request.reference(), null, TopUpStatus.REJECTED, "Invalid amount");
        }

        if (request.callbackUrl() == null || request.callbackUrl().isBlank()) {
            return new TopUpStatus(request.reference(), null, TopUpStatus.REJECTED, "Callback URL is required");
        }

        callbackUrls.put(request.reference(), request.callbackUrl());
        acceptedAt.put(request.reference(), clock.instant());
        return new TopUpStatus(
                request.reference(), "TUN-" + transactionCounter.incrementAndGet(), TopUpStatus.ACCEPTED, null);
    }
}
