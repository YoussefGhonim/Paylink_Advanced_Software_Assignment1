package com.paylink.payments.application.port;

/**
 * A biller's answer in one common shape for every biller.
 */
public record BillerResult(
        BillerOutcome outcome,
        String billerReference,
        String message) {

    public static BillerResult success(String billerReference) {
        return new BillerResult(BillerOutcome.SUCCESS, billerReference, null);
    }

    public static BillerResult refused(String reason) {
        return new BillerResult(BillerOutcome.REFUSED, null, reason);
    }

    public static BillerResult pending() {
        return new BillerResult(BillerOutcome.PENDING, null, null);
    }

    public static BillerResult timeout() {
        return new BillerResult(BillerOutcome.TIMEOUT, null, null);
    }
}
