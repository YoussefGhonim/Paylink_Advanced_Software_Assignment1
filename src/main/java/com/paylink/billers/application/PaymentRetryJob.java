package com.paylink.billers.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Looks for Unknown payments that are due for a retry, every 30 seconds. */
@Component
public class PaymentRetryJob {

    private final PaymentRetryService retryService;

    public PaymentRetryJob(PaymentRetryService retryService) {
        this.retryService = retryService;
    }

    @Scheduled(fixedDelayString = "${paylink.billers.retry.check-every:PT30S}")
    public void run() {
        retryService.retryDuePayments();
    }
}
