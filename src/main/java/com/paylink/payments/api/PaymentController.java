package com.paylink.payments.api;

import com.paylink.payments.application.PayCommand;
import com.paylink.payments.application.PaymentQueryService;
import com.paylink.payments.application.PaymentResult;
import com.paylink.payments.application.PaymentService;
import com.paylink.payments.application.PaymentView;
import com.paylink.payments.application.QuoteResult;

import jakarta.validation.Valid;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Customer and agent payment endpoints (FR-8, FR-9, FR-10, FR-17, FR-20).
 */
@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentQueryService queryService;
    private final CurrentUserProvider currentUserProvider;

    public PaymentController(
            PaymentService paymentService,
            PaymentQueryService queryService,
            CurrentUserProvider currentUserProvider) {

        this.paymentService = paymentService;
        this.queryService = queryService;
        this.currentUserProvider = currentUserProvider;
    }

    /** POST /api/payments/quote: the fee before paying. */
    @PostMapping("/quote")
    public QuoteResult quote(@Valid @RequestBody QuoteRequest request) {
        return queryService.quote(request.serviceId(), request.billAmount());
    }

    /**
     * POST /api/payments with header Idempotency-Key. Sending the same key
     * again returns the first result instead of paying twice.
     */
    @PostMapping
    public PaymentResult pay(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody PayRequest request,
            Authentication authentication) {

        CurrentUser user = currentUserProvider.current(authentication);

        Long customerId;
        Long agentId;

        if (user.isCustomer()) {

            if (request.customerId() != null && !request.customerId().equals(user.userId())) {
                throw new AccessDeniedException("Customers can only pay for themselves");
            }

            customerId = user.userId();
            agentId = null;

        } else if (user.isAgent()) {

            if (request.customerId() == null) {
                throw new IllegalArgumentException("customerId is required when an agent pays");
            }

            customerId = request.customerId();
            agentId = user.userId();

        } else {
            throw new AccessDeniedException("Only customers and agents can pay bills");
        }

        return paymentService.pay(new PayCommand(
                customerId,
                agentId,
                request.serviceId(),
                idempotencyKey,
                request.billAmount(),
                request.inputData()));
    }

    /** GET /api/payments/{reference}: status of one of my payments. */
    @GetMapping("/{reference}")
    public PaymentView status(
            @PathVariable("reference") String reference,
            Authentication authentication) {

        CurrentUser user = requireCustomer(authentication);
        return queryService.findForCustomer(reference, user.userId());
    }

    /** GET /api/payments: my payment history, newest first. */
    @GetMapping
    public List<PaymentView> history(Authentication authentication) {

        CurrentUser user = requireCustomer(authentication);
        return queryService.historyForCustomer(user.userId());
    }

    private CurrentUser requireCustomer(Authentication authentication) {

        CurrentUser user = currentUserProvider.current(authentication);

        if (!user.isCustomer()) {
            throw new AccessDeniedException("Only customers can view their payments");
        }

        return user;
    }
}
