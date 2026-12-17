package com.paylink.billers.integration;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Factory pattern: hands out the right adapter for a biller code. Spring
 * gives it every BillerAdapter it finds, so adding a biller never means
 * changing this class or the payment flow (hard case #8).
 */
@Component
public class BillerAdapterFactory {

    private final Map<String, BillerAdapter> adaptersByCode = new HashMap<>();

    public BillerAdapterFactory(List<BillerAdapter> adapters) {

        for (BillerAdapter adapter : adapters) {
            BillerAdapter previous = adaptersByCode.putIfAbsent(adapter.billerCode(), adapter);

            if (previous != null) {
                throw new IllegalStateException("Two adapters for biller " + adapter.billerCode());
            }
        }
    }

    public BillerAdapter adapterFor(String billerCode) {

        BillerAdapter adapter = billerCode == null ? null : adaptersByCode.get(billerCode);

        if (adapter == null) {
            throw new UnknownBillerException(billerCode);
        }

        return adapter;
    }

    public Set<String> billerCodes() {
        return Set.copyOf(adaptersByCode.keySet());
    }
}
