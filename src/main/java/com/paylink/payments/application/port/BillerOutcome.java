package com.paylink.payments.application.port;

/**
 * What a biller answered, after the adapter translated its own format.
 */
public enum BillerOutcome {
    /** The biller confirmed the payment. */
    SUCCESS,
    /** The biller refused (for example account closed). */
    REFUSED,
    /** Accepted for later processing; the result comes in a callback (TopUpNet, A-20). */
    PENDING,
    /** No answer in time: the outcome is unknown and the money stays held. */
    TIMEOUT
}
