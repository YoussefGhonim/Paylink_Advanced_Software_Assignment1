package com.paylink.payments.infrastructure;

import com.paylink.payments.application.port.BillerCatalog;

import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Placeholder until Member 3's biller catalog exists: knows no services.
 * Member 3 replaces it with a BillerCatalog marked @Primary.
 */
@Component
public class NotConnectedBillerCatalog implements BillerCatalog {

    @Override
    public Optional<String> findBillerCode(Long serviceId) {
        return Optional.empty();
    }
}
