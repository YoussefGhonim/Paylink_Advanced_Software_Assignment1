package com.paylink.billers.application;

import java.time.LocalDateTime;
import java.util.List;

/** Finds Unknown payments that are due for a retry, and writes down each retry. */
public interface UnknownPayments {

    /**
     * Unknown payments asked about fewer than maxAttempts times whose next
     * retry time has come. A payment never asked about is due once it has
     * been Unknown since firstDueBefore.
     */
    List<UnknownPayment> dueForRetry(LocalDateTime now, LocalDateTime firstDueBefore, int maxAttempts);

    /**
     * Saves one more retry and when the next one is (null: none left).
     * False when someone else changed the payment meanwhile: then skip it.
     */
    boolean recordAttempt(UnknownPayment payment, int attempts, LocalDateTime nextRetryAt);
}
