package com.paylink.billers.application;

import com.paylink.payments.application.port.BillerResult;

import java.util.Optional;

/**
 * What the biller module needs from Member 2's payments: find a payment
 * and tell it a biller's later answer (callback or re-query).
 */
public interface PaymentUpdates {

    Optional<Long> findPaymentId(String paymentReference);

    void billerAnswered(String paymentReference, BillerResult result);
}
