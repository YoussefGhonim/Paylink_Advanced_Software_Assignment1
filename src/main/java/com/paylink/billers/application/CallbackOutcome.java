package com.paylink.billers.application;

/** What PayLink did with a callback. */
public enum CallbackOutcome {
    /** The first callback: the payment was completed or failed with it. */
    PROCESSED,
    /** The payment already had its callback: ignored, but logged (hard case #6). */
    DUPLICATE
}
