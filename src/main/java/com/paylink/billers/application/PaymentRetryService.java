package com.paylink.billers.application;

import com.paylink.billers.domain.RetrySchedule;
import com.paylink.billers.integration.BillerAdapterFactory;
import com.paylink.billers.integration.UnknownBillerException;
import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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

        LocalDateTime now = LocalDateTime.now(clock);
        List<UnknownPayment> due = unknownPayments.dueForRetry(
                now, now.minus(schedule.firstWait()), schedule.maxAttempts());

        int settled = 0;
        for (UnknownPayment payment : due) {
            if (retry(payment, now)) {
                settled++;
            }
        }

        return settled;
    }

    private boolean retry(UnknownPayment payment, LocalDateTime now) {

        BillerResult answer = askBiller(payment);
        int attempts = payment.retryCount() + 1;
        boolean clear = answer.outcome() == BillerOutcome.SUCCESS || answer.outcome() == BillerOutcome.REFUSED;

        LocalDateTime next = clear ? null : schedule.waitAfter(attempts).map(now::plus).orElse(null);

        // write the attempt first: if someone else changed the payment meanwhile, leave it alone
        if (!unknownPayments.recordAttempt(payment, attempts, next)) {
            return false;
        }

        if (clear) {
            payments.billerAnswered(payment.reference(), answer);
            return true;
        }

        if (next == null) {
            LOG.warn("Payment {} still Unknown after {} retries: left for reconciliation",
                    payment.reference(), attempts);
        }

        return false;
    }

    private BillerResult askBiller(UnknownPayment payment) {

        Optional<String> billerCode = catalog.ownerBillerCode(payment.serviceId());

        if (billerCode.isEmpty()) {
            return BillerResult.timeout();
        }

        try {
            return adapters.adapterFor(billerCode.get()).checkStatus(payment.reference());
        } catch (UnknownBillerException | IllegalStateException e) {
            return BillerResult.timeout();
        }
    }
}
