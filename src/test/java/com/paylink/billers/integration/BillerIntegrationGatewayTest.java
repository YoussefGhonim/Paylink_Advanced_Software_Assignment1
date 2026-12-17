package com.paylink.billers.integration;

import com.paylink.payments.application.port.BillerOutcome;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BillerIntegrationGatewayTest {

    @Test
    void shouldSendPaymentThroughAdapterOfItsBiller() {

        BillerIntegrationGateway gateway = new BillerIntegrationGateway(new BillerAdapterFactory(List.of(
                BillerAdapterFactoryTest.adapter("ELECTROCO"),
                BillerAdapterFactoryTest.adapter("AQUACO"))));

        BillerResult result = gateway.pay(request("AQUACO"));

        assertEquals(BillerResult.success("AQUACO-1"), result);
    }

    @Test
    void shouldRefuseBillerWithoutAdapterSinceNothingWasSent() {

        BillerIntegrationGateway gateway = new BillerIntegrationGateway(new BillerAdapterFactory(List.of()));

        assertEquals(BillerOutcome.REFUSED, gateway.pay(request("NETCO")).outcome());
    }

    @Test
    void shouldTreatUnexpectedCrashAsNoAnswer() {

        BillerAdapter crashing = new BillerAdapter() {

            @Override
            public String billerCode() {
                return "ELECTROCO";
            }

            @Override
            public BillerResult pay(BillerPaymentRequest request) {
                throw new IllegalStateException("connection reset");
            }
        };

        BillerIntegrationGateway gateway = new BillerIntegrationGateway(new BillerAdapterFactory(List.of(crashing)));

        assertEquals(BillerOutcome.TIMEOUT, gateway.pay(request("ELECTROCO")).outcome());
    }

    private static BillerPaymentRequest request(String billerCode) {
        return new BillerPaymentRequest("PL-1", billerCode, 1L, "{}", new BigDecimal("100.00"));
    }
}
