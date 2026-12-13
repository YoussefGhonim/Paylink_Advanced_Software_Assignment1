package com.paylink.billers.integration.topupnet;

import com.paylink.payments.application.port.BillerResult;

/**
 * TopUpNet's status words turned into PayLink's outcomes, in one place.
 * Used for its first answer (adapter) and for its later callback.
 */
public final class TopUpNetResults {

    private TopUpNetResults() {
    }

    public static BillerResult from(String status, String transactionId, String reason) {

        return switch (String.valueOf(status)) {
            case "ACCEPTED" -> BillerResult.pending();
            case "SUCCESS" -> BillerResult.success(transactionId);
            case "REJECTED", "FAILED" -> BillerResult.refused("TopUpNet refused: " + reason);
            default -> BillerResult.timeout();
        };
    }
}
