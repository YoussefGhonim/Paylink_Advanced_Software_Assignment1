package com.paylink.billers.application;

import com.paylink.billers.infrastructure.BillerCallbackRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;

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
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
