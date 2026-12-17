package com.paylink.billers.integration;

import com.paylink.payments.application.port.BillerGateway;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Connects Member 2's payment flow to the real biller integrations.
 * Marked @Primary so Spring uses it instead of NotConnectedBillerGateway.
 */
@Component
@Primary
public class BillerIntegrationGateway implements BillerGateway {

    private static final Logger LOG = LoggerFactory.getLogger(BillerIntegrationGateway.class);

    private final BillerAdapterFactory adapters;

    public BillerIntegrationGateway(BillerAdapterFactory adapters) {
        this.adapters = adapters;
    }

    @Override
    public BillerResult pay(BillerPaymentRequest request) {

        BillerAdapter adapter;
        try {
            adapter = adapters.adapterFor(request.billerCode());
        } catch (UnknownBillerException e) {
            // nothing was sent, so refusing is safe: the hold is released
            return BillerResult.refused(e.getMessage());
        }

        try {
            return adapter.pay(request);
        } catch (RuntimeException e) {
            // we cannot know if the biller got the payment: Unknown, asked again later
            LOG.warn("Payment {} to {} failed: {}", request.paymentReference(), request.billerCode(), e.getMessage());
            return BillerResult.timeout();
        }
    }
}
