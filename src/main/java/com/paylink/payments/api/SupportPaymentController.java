package com.paylink.payments.api;

import com.paylink.payments.application.PaymentDetails;
import com.paylink.payments.application.PaymentQueryService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Support search by payment reference, with the full history (FR-20).
 * Only SUPPORT users reach it (PaymentSecurityConfig).
 */
@RestController
@RequestMapping("/api/support/payments")
public class SupportPaymentController {

    private final PaymentQueryService queryService;

    public SupportPaymentController(PaymentQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/{reference}")
    public PaymentDetails find(@PathVariable("reference") String reference) {
        return queryService.findForSupport(reference);
    }
}
