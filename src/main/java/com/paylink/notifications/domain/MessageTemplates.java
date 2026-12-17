package com.paylink.notifications.domain;

import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * The message templates. Each payment status that the customer must hear about has one template.
 * Statuses in the middle of the flow (Initiated, FundsHeld, SentToBiller) send nothing.
 */
public final class MessageTemplates {

    private MessageTemplates() {
    }

    public static Optional<MessageText> forPayment(PaymentStatus status, String reference,
                                                   BigDecimal totalAmount, String failureReason) {
        String amount = totalAmount == null ? "" : totalAmount.toPlainString() + " EGP";
        String reason = failureReason == null || failureReason.isBlank() ? "no reason was given" : failureReason;

        return switch (status) {
            case COMPLETED -> message("PAYMENT_COMPLETED",
                    "PayLink: your payment " + reference + " of " + amount + " was completed.");
            case FAILED -> message("PAYMENT_FAILED",
                    "PayLink: your payment " + reference + " failed: " + reason
                            + ". Your money will be returned to your wallet.");
            case REJECTED -> message("PAYMENT_REJECTED",
                    "PayLink: your payment " + reference + " was rejected: " + reason + ".");
            case UNKNOWN -> message("PAYMENT_UNKNOWN",
                    "PayLink: your payment " + reference + " is being processed. "
                            + "Your money is held and you will get a message when it is done.");
            case REFUNDED -> message("PAYMENT_REFUNDED",
                    "PayLink: " + amount + " for payment " + reference + " was returned to your wallet.");
            case INITIATED, FUNDS_HELD, SENT_TO_BILLER -> Optional.empty();
        };
    }

    private static Optional<MessageText> message(String templateCode, String text) {
        return Optional.of(new MessageText(templateCode, text));
    }
}
