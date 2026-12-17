package com.paylink.billers.infrastructure;

import com.paylink.billers.application.PaymentUpdates;
import com.paylink.payments.application.PaymentService;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.infrastructure.PaymentRepository;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Passes biller answers to Member 2's PaymentService.handleBillerResult.
 * Callbacks and retries run outside any web request, so this opens the
 * transaction itself: the wallet settlement and the payment's new state
 * are then saved together, or not at all.
 */
@Component
public class PaymentServiceUpdates implements PaymentUpdates {

    private final PaymentRepository paymentRepository;
    private final PaymentService paymentService;

    public PaymentServiceUpdates(PaymentRepository paymentRepository, PaymentService paymentService) {
        this.paymentRepository = paymentRepository;
        this.paymentService = paymentService;
    }

    @Override
    public Optional<Long> findPaymentId(String paymentReference) {
        return paymentRepository.findByReference(paymentReference).map(Payment::getId);
    }

    @Override
    @Transactional
    public void billerAnswered(String paymentReference, BillerResult result) {
        paymentService.handleBillerResult(paymentReference, result);
    }
}
