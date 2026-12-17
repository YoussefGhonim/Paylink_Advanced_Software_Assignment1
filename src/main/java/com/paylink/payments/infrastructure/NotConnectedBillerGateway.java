package com.paylink.payments.infrastructure;

import com.paylink.payments.application.port.BillerGateway;
import com.paylink.payments.application.port.BillerPaymentRequest;
import com.paylink.payments.application.port.BillerResult;

import org.springframework.stereotype.Component;

/**
 * Placeholder until Member 3's biller adapters exist. Refusing is the safe
 * choice: the hold is released and no money is lost.
 * Member 3 replaces it with a BillerGateway marked @Primary.
 */
@Component
public class NotConnectedBillerGateway implements BillerGateway {

    @Override
    public BillerResult pay(BillerPaymentRequest request) {
        return BillerResult.refused("Biller integration is not connected yet");
    }
}
