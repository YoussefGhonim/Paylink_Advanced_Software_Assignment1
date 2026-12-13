package com.paylink.billers.infrastructure;

import com.paylink.billers.application.PaymentUpdates;
import com.paylink.payments.application.PaymentService;
import com.paylink.payments.application.port.BillerResult;
import com.paylink.payments.domain.Payment;
import com.paylink.payments.infrastructure.PaymentRepository;

import org.springframework.stereotype.Component;

import java.util.Optional;

/** Passes biller answers to Member 2's PaymentService.handleBillerResult. */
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
    public void billerAnswered(String paymentReference, BillerResult result) {
        paymentService.handleBillerResult(paymentReference, result);
    }
}
