package com.paylink.billers.integration;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Factory pattern: hands out the right adapter for a biller code. Spring
 * gives it every BillerAdapter it finds, so adding a biller never means
 * changing this class or the payment flow (hard case #8).
 */
@Component
public class BillerAdapterFactory {

    public BillerAdapterFactory(List<BillerAdapter> adapters) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public BillerAdapter adapterFor(String billerCode) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public Set<String> billerCodes() {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
