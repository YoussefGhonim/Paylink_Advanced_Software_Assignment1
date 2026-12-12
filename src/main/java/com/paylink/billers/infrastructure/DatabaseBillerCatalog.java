package com.paylink.billers.infrastructure;

import com.paylink.billers.application.CatalogService;
import com.paylink.payments.application.port.BillerCatalog;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Connects Member 2's payment flow to the real biller catalog. Marked
 * @Primary so Spring uses it instead of the NotConnectedBillerCatalog
 * placeholder.
 */
@Component
@Primary
public class DatabaseBillerCatalog implements BillerCatalog {

    private final CatalogService catalogService;

    public DatabaseBillerCatalog(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @Override
    public Optional<String> findBillerCode(Long serviceId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
