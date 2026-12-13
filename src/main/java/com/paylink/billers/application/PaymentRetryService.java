package com.paylink.billers.application;

import com.paylink.billers.domain.RetrySchedule;
import com.paylink.billers.integration.BillerAdapterFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;

/**
 * Asks billers again about Unknown payments (FR-13, hard case #2). A clear
 * answer (paid or not paid) goes to the payment flow, which completes or
 * fails the payment. No clear answer: try again later, at most 3 times,
 * then leave the payment for reconciliation.
 */
@Service
public class PaymentRetryService {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentRetryService.class);

    private final UnknownPayments unknownPayments;
    private final CatalogService catalog;
    private final BillerAdapterFactory adapters;
    private final PaymentUpdates payments;
    private final RetrySchedule schedule;
    private final Clock clock;

    public PaymentRetryService(
            UnknownPayments unknownPayments,
            CatalogService catalog,
            BillerAdapterFactory adapters,
            PaymentUpdates payments,
            RetrySchedule schedule,
            Clock clock) {
        this.unknownPayments = unknownPayments;
        this.catalog = catalog;
        this.adapters = adapters;
        this.payments = payments;
        this.schedule = schedule;
        this.clock = clock;
    }

    /** Asks about every payment that is due; returns how many got a clear answer. */
    public int retryDuePayments() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
