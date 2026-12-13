package com.paylink.billers.application;

import com.paylink.billers.domain.BillerCallback;
import com.paylink.billers.infrastructure.BillerCallbackRepository;
import com.paylink.billers.integration.topupnet.TopUpNetResults;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Receives TopUpNet's late answers (FR-14). The first callback of a payment
 * completes or fails it; any later one is saved as a duplicate and ignored,
 * so a payment is never completed twice (hard case #6).
 */
@Service
public class TopUpNetCallbackService {

    private static final Logger LOG = LoggerFactory.getLogger(TopUpNetCallbackService.class);

    private final BillerCallbackRepository callbacks;
    private final PaymentUpdates payments;
    private final Clock clock;

    public TopUpNetCallbackService(BillerCallbackRepository callbacks, PaymentUpdates payments, Clock clock) {
        this.callbacks = callbacks;
        this.payments = payments;
        this.clock = clock;
    }

    public CallbackOutcome receive(TopUpNetCallback callback, String rawPayload) {

        BillerResult result = toResult(callback);

        Long paymentId = payments.findPaymentId(callback.reference())
                .orElseThrow(() -> new InvalidCallbackException("No payment " + callback.reference()));

        LocalDateTime now = LocalDateTime.now(clock);

        if (callbacks.existsByPaymentIdAndDuplicateFalse(paymentId)) {
            return saveDuplicate(callback, paymentId, rawPayload, now);
        }

        try {
            callbacks.saveAndFlush(BillerCallback.first(
                    paymentId, callback.transactionId(), callback.status(), rawPayload, now));
        } catch (DataIntegrityViolationException e) {
            // the same callback arrived twice at the same moment and the other one was saved first
            return saveDuplicate(callback, paymentId, rawPayload, now);
        }

        payments.billerAnswered(callback.reference(), result);
        return CallbackOutcome.PROCESSED;
    }

    private CallbackOutcome saveDuplicate(
            TopUpNetCallback callback, Long paymentId, String rawPayload, LocalDateTime now) {

        callbacks.save(BillerCallback.duplicate(
                paymentId, callback.transactionId(), callback.status(), rawPayload, now));

        LOG.info("Duplicate TopUpNet callback for payment {} ignored ({})", callback.reference(), callback.status());
        return CallbackOutcome.DUPLICATE;
    }

    private static BillerResult toResult(TopUpNetCallback callback) {

        if (callback == null || callback.reference() == null || callback.reference().isBlank()) {
            throw new InvalidCallbackException("Callback has no payment reference");
        }

        BillerResult result = TopUpNetResults.from(callback.status(), callback.transactionId(), callback.reason());

        // a callback must carry the final result: success or failure
        if (result.outcome() != BillerOutcome.SUCCESS && result.outcome() != BillerOutcome.REFUSED) {
            throw new InvalidCallbackException("Unknown callback status " + callback.status());
        }

        return result;
    }
}
