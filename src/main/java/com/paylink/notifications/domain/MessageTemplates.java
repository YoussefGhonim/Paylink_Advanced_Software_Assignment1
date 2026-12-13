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

        switch (status) {
            case COMPLETED:
                return Optional.of(new MessageText("PAYMENT_COMPLETED",
                        "PayLink: your payment " + reference + " of " + amount + " was completed."));
            case FAILED:
                return Optional.of(new MessageText("PAYMENT_FAILED",
                        "PayLink: your payment " + reference + " failed: " + reason
                                + ". Your money will be returned to your wallet."));
            case REJECTED:
                return Optional.of(new MessageText("PAYMENT_REJECTED",
                        "PayLink: your payment " + reference + " was rejected: " + reason + "."));
            case UNKNOWN:
                return Optional.of(new MessageText("PAYMENT_UNKNOWN",
                        "PayLink: your payment " + reference + " is being processed. "
                                + "Your money is held and you will get a message when it is done."));
            case REFUNDED:
                return Optional.of(new MessageText("PAYMENT_REFUNDED",
                        "PayLink: " + amount + " for payment " + reference + " was returned to your wallet."));
            default:
                return Optional.empty();
        }
    }
}
