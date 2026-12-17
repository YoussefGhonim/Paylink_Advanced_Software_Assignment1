package com.paylink.billers.application;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.domain.CatalogStatus;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CatalogServiceTest {

    private static final Long ELECTRICITY_SERVICE = 1L;

    private BillerRepository billerRepository;
    private BillerServiceRepository serviceRepository;
    private CatalogService catalogService;

    private Biller electroCo;
    private BillerService electricity;

    @BeforeEach
    void setUp() {

        billerRepository = mock(BillerRepository.class);
        serviceRepository = mock(BillerServiceRepository.class);
        catalogService = new CatalogService(billerRepository, serviceRepository);

        electroCo = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);
        electricity = electroCo.addService("Home electricity bill", new BigDecimal("5.00"), new BigDecimal("10000.00"));
        electricity.addInputField("meter_number", "Meter number", true, "[0-9]{11}");
    }

    @Test
    void shouldShowActiveBillersWithServicesAndInputFields() {

        when(billerRepository.findByStatusOrderByNameAsc(CatalogStatus.ACTIVE)).thenReturn(List.of(electroCo));

        List<BillerView> catalog = catalogService.customerCatalog();

        assertEquals(1, catalog.size());
        assertEquals("ELECTROCO", catalog.get(0).code());

        ServiceView service = catalog.get(0).services().get(0);
        assertEquals("Home electricity bill", service.name());
        assertEquals("meter_number", service.inputFields().get(0).fieldName());
        assertTrue(service.inputFields().get(0).required());
    }

    @Test
    void shouldHideDisabledServices() {

        BillerService prepaid = electroCo.addService("Prepaid card", new BigDecimal("5.00"), new BigDecimal("500.00"));
        prepaid.disable();

        when(billerRepository.findByStatusOrderByNameAsc(CatalogStatus.ACTIVE)).thenReturn(List.of(electroCo));

        List<ServiceView> services = catalogService.customerCatalog().get(0).services();

        assertEquals(1, services.size());
        assertEquals("Home electricity bill", services.get(0).name());
    }

    @Test
    void shouldHideBillerWithNoActiveService() {

        electricity.disable();

        when(billerRepository.findByStatusOrderByNameAsc(CatalogStatus.ACTIVE)).thenReturn(List.of(electroCo));

        assertTrue(catalogService.customerCatalog().isEmpty());
    }

    @Test
    void shouldFindBillerCodeOfAvailableService() {

        when(serviceRepository.findById(ELECTRICITY_SERVICE)).thenReturn(Optional.of(electricity));

        assertEquals(Optional.of("ELECTROCO"), catalogService.billerCodeOf(ELECTRICITY_SERVICE));
    }

    @Test
    void shouldNotOfferDisabledService() {

        electricity.disable();
        when(serviceRepository.findById(ELECTRICITY_SERVICE)).thenReturn(Optional.of(electricity));

        assertEquals(Optional.empty(), catalogService.billerCodeOf(ELECTRICITY_SERVICE));
    }

    @Test
    void shouldNotOfferServiceOfDisabledBiller() {

        electroCo.disable();
        when(serviceRepository.findById(ELECTRICITY_SERVICE)).thenReturn(Optional.of(electricity));

        assertEquals(Optional.empty(), catalogService.billerCodeOf(ELECTRICITY_SERVICE));
    }

    @Test
    void shouldNotFindUnknownService() {

        assertEquals(Optional.empty(), catalogService.billerCodeOf(999L));
    }

    @Test
    void shouldGiveAvailableServiceForInquiry() {

        when(serviceRepository.findById(ELECTRICITY_SERVICE)).thenReturn(Optional.of(electricity));

        assertEquals(electricity, catalogService.availableService(ELECTRICITY_SERVICE));
    }

    @Test
    void shouldRefuseInquiryForDisabledService() {

        electricity.disable();
        when(serviceRepository.findById(ELECTRICITY_SERVICE)).thenReturn(Optional.of(electricity));

        assertThrows(ServiceNotAvailableException.class, () -> catalogService.availableService(ELECTRICITY_SERVICE));
    }
}
