package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.CatalogStatus;
import com.paylink.billers.domain.ServiceInputField;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        return billers.findAll().stream().map(AdminBillerView::from).toList();
    }

    @Transactional
    public AdminBillerView createBiller(
            Long adminId, String code, String name, BillerCategory category, BillerProtocol protocol) {

        if (code != null && billers.findByCode(code).isPresent()) {
            throw new DuplicateBillerException(code);
        }

        Biller biller = new Biller(code, name, category, protocol);
        billers.save(biller);

        audit.record(adminId, "CREATE_BILLER", BILLER, biller.getId(), null, describe(biller));
        return AdminBillerView.from(biller);
    }

    @Transactional
    public AdminBillerView editBiller(
            Long adminId, String code, String name, BillerCategory category, BillerProtocol protocol) {

        Biller biller = biller(code);
        String before = describe(biller);

        biller.edit(name, category, protocol);

        audit.record(adminId, "EDIT_BILLER", BILLER, biller.getId(), before, describe(biller));
        return AdminBillerView.from(biller);
    }

    /** Disabled billers disappear from the catalog and cannot be paid; old payments stay. */
    @Transactional
    public AdminBillerView setBillerActive(Long adminId, String code, boolean active) {

        Biller biller = biller(code);
        String before = status(biller.getStatus());

        if (active) {
            biller.enable();
        } else {
            biller.disable();
        }

        audit.record(adminId, active ? "ENABLE_BILLER" : "DISABLE_BILLER", BILLER, biller.getId(),
                before, status(biller.getStatus()));
        return AdminBillerView.from(biller);
    }

    @Transactional
    public AdminServiceView addService(
            Long adminId, String billerCode, String name, BigDecimal minAmount, BigDecimal maxAmount,
            List<NewInputField> inputFields) {

        Biller biller = biller(billerCode);

        boolean nameTaken = biller.getServices().stream().anyMatch(service -> service.getName().equals(name));
        if (nameTaken) {
            throw new IllegalArgumentException("Biller " + billerCode + " already has a service named " + name);
        }

        BillerService service = biller.addService(name, minAmount, maxAmount);

        for (NewInputField field : inputFields == null ? List.<NewInputField>of() : inputFields) {
            service.addInputField(field.fieldName(), field.label(), field.required(), field.validationRegex());
        }

        services.save(service);

        audit.record(adminId, "CREATE_SERVICE", SERVICE, service.getId(), null, describe(service));
        return AdminServiceView.from(service);
    }

    @Transactional
    public AdminServiceView editService(
            Long adminId, Long serviceId, String name, BigDecimal minAmount, BigDecimal maxAmount) {

        BillerService service = service(serviceId);
        String before = describe(service);

        service.edit(name, minAmount, maxAmount);

        audit.record(adminId, "EDIT_SERVICE", SERVICE, service.getId(), before, describe(service));
        return AdminServiceView.from(service);
    }

    @Transactional
    public AdminServiceView addInputField(Long adminId, Long serviceId, NewInputField field) {

        BillerService service = service(serviceId);
        String before = describe(service);

        service.addInputField(field.fieldName(), field.label(), field.required(), field.validationRegex());

        audit.record(adminId, "ADD_INPUT_FIELD", SERVICE, service.getId(), before, describe(service));
        return AdminServiceView.from(service);
    }

    @Transactional
    public AdminServiceView setServiceActive(Long adminId, Long serviceId, boolean active) {

        BillerService service = service(serviceId);
        String before = status(service.getStatus());

        if (active) {
            service.enable();
        } else {
            service.disable();
        }

        audit.record(adminId, active ? "ENABLE_SERVICE" : "DISABLE_SERVICE", SERVICE, service.getId(),
                before, status(service.getStatus()));
        return AdminServiceView.from(service);
    }

    private Biller biller(String code) {
        return billers.findByCode(code).orElseThrow(() -> new CatalogItemNotFoundException("No biller " + code));
    }

    private BillerService service(Long serviceId) {

        return (serviceId == null ? Optional.<BillerService>empty() : services.findById(serviceId))
                .orElseThrow(() -> new CatalogItemNotFoundException("No service " + serviceId));
    }

    // the audit log keeps old and new values as JSON

    private static String describe(Biller biller) {

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("code", biller.getCode());
        values.put("name", biller.getName());
        values.put("category", biller.getCategory());
        values.put("protocol", biller.getProtocol());
        values.put("status", biller.getStatus());
        return JSON.writeValueAsString(values);
    }

    private static String describe(BillerService service) {

        Map<String, Object> values = new LinkedHashMap<>();
        values.put("name", service.getName());
        values.put("minAmount", service.getMinAmount());
        values.put("maxAmount", service.getMaxAmount());
        values.put("fields", service.getInputFields().stream().map(ServiceInputField::getFieldName).toList());
        values.put("status", service.getStatus());
        return JSON.writeValueAsString(values);
    }

    private static String status(CatalogStatus status) {
        return JSON.writeValueAsString(Map.of("status", status));
    }
}
