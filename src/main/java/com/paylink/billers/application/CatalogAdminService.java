package com.paylink.billers.application;

import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

/**
 * Admin changes to the biller catalog (FR-6): add, edit, disable and
 * enable billers and services. Nothing is ever deleted, and every change
 * is written to the audit log.
 */
@Service
public class CatalogAdminService {

    private static final String BILLER = "BILLER";
    private static final String SERVICE = "BILLER_SERVICE";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final BillerRepository billers;
    private final BillerServiceRepository services;
    private final CatalogAudit audit;

    public CatalogAdminService(BillerRepository billers, BillerServiceRepository services, CatalogAudit audit) {
        this.billers = billers;
        this.services = services;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<AdminBillerView> allBillers() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminBillerView createBiller(
            Long adminId, String code, String name, BillerCategory category, BillerProtocol protocol) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminBillerView editBiller(
            Long adminId, String code, String name, BillerCategory category, BillerProtocol protocol) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /** Disabled billers disappear from the catalog and cannot be paid; old payments stay. */
    @Transactional
    public AdminBillerView setBillerActive(Long adminId, String code, boolean active) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminServiceView addService(
            Long adminId, String billerCode, String name, BigDecimal minAmount, BigDecimal maxAmount,
            List<NewInputField> inputFields) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminServiceView editService(
            Long adminId, Long serviceId, String name, BigDecimal minAmount, BigDecimal maxAmount) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminServiceView addInputField(Long adminId, Long serviceId, NewInputField field) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Transactional
    public AdminServiceView setServiceActive(Long adminId, Long serviceId, boolean active) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
