package com.paylink.billers.application;

import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Reads the biller catalog: what customers can see (FR-7) and which biller
 * offers a service (used by the payment flow).
 */
@Service
public class CatalogService {

    private final BillerRepository billerRepository;
    private final BillerServiceRepository serviceRepository;

    public CatalogService(BillerRepository billerRepository, BillerServiceRepository serviceRepository) {
        this.billerRepository = billerRepository;
        this.serviceRepository = serviceRepository;
    }

    /** Active billers with their active services and input fields (FR-7). */
    @Transactional(readOnly = true)
    public List<BillerView> customerCatalog() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * The code of the biller offering this service, only while the service
     * can be paid. Empty for unknown or disabled services and billers.
     */
    @Transactional(readOnly = true)
    public Optional<String> billerCodeOf(Long serviceId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
