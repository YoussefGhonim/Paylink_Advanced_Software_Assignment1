package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.CatalogStatus;
import com.paylink.billers.domain.ServiceInputField;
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

        return billerRepository.findByStatusOrderByNameAsc(CatalogStatus.ACTIVE).stream()
                .map(this::toView)
                .filter(biller -> !biller.services().isEmpty())
                .toList();
    }

    /**
     * The code of the biller offering this service, only while the service
     * can be paid. Empty for unknown or disabled services and billers.
     */
    @Transactional(readOnly = true)
    public Optional<String> billerCodeOf(Long serviceId) {

        if (serviceId == null) {
            return Optional.empty();
        }

        return serviceRepository.findById(serviceId)
                .filter(BillerService::isAvailable)
                .map(service -> service.getBiller().getCode());
    }

    private BillerView toView(Biller biller) {

        List<ServiceView> services = biller.getServices().stream()
                .filter(BillerService::isActive)
                .map(this::toView)
                .toList();

        return new BillerView(biller.getCode(), biller.getName(), biller.getCategory(), services);
    }

    private ServiceView toView(BillerService service) {

        List<InputFieldView> fields = service.getInputFields().stream()
                .map(this::toView)
                .toList();

        return new ServiceView(
                service.getId(), service.getName(), service.getMinAmount(), service.getMaxAmount(), fields);
    }

    private InputFieldView toView(ServiceInputField field) {

        return new InputFieldView(
                field.getFieldName(), field.getLabel(), field.isRequired(), field.getValidationRegex());
    }
}
