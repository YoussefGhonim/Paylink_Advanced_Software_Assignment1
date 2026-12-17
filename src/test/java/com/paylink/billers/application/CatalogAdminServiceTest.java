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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CatalogAdminServiceTest {

    private static final Long ADMIN = 1L;
    private static final Long ELECTRICITY = 10L;

    private BillerRepository billers;
    private BillerServiceRepository services;
    private RecordingCatalogAudit audit;
    private CatalogAdminService admin;

    private Biller electroCo;
    private BillerService electricity;

    @BeforeEach
    void setUp() {

        billers = mock(BillerRepository.class);
        services = mock(BillerServiceRepository.class);
        audit = new RecordingCatalogAudit();
        admin = new CatalogAdminService(billers, services, audit);

        electroCo = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);
        electricity = electroCo.addService(
                "Home electricity bill", new BigDecimal("5.00"), new BigDecimal("10000.00"));

        when(billers.findByCode("ELECTROCO")).thenReturn(Optional.of(electroCo));
        when(services.findById(ELECTRICITY)).thenReturn(Optional.of(electricity));
    }

    @Test
    void shouldAddNewBillerAndAuditIt() {

        AdminBillerView netCo = admin.createBiller(
                ADMIN, "NETCO", "NetCo", BillerCategory.INTERNET, BillerProtocol.BATCH_CSV);

        assertEquals("NETCO", netCo.code());
        assertEquals(CatalogStatus.ACTIVE, netCo.status());
        assertTrue(audit.entries().get(0).startsWith("1 CREATE_BILLER"));
    }

    @Test
    void shouldRefuseSecondBillerWithSameCode() {

        assertThrows(DuplicateBillerException.class, () -> admin.createBiller(
                ADMIN, "ELECTROCO", "Another", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON));
    }

    @Test
    void shouldEditBillerAndKeepOldValuesInAudit() {

        admin.editBiller(ADMIN, "ELECTROCO", "ElectroCo Egypt", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);

        assertEquals("ElectroCo Egypt", electroCo.getName());
        assertTrue(audit.entries().get(0).contains("\"name\":\"ElectroCo\""));
        assertTrue(audit.entries().get(0).contains("-> {\"code\":\"ELECTROCO\",\"name\":\"ElectroCo Egypt\""));
    }

    @Test
    void shouldDisableBillerSoItsServicesCannotBePaid() {

        admin.setBillerActive(ADMIN, "ELECTROCO", false);

        assertFalse(electricity.isAvailable());
        assertEquals("1 DISABLE_BILLER {\"status\":\"ACTIVE\"} -> {\"status\":\"DISABLED\"}", audit.entries().get(0));
    }

    @Test
    void shouldAddServiceWithItsInputFields() {

        AdminServiceView prepaid = admin.addService(ADMIN, "ELECTROCO", "Prepaid card",
                new BigDecimal("10.00"), new BigDecimal("500.00"),
                List.of(new NewInputField("card_number", "Card number", true, "[0-9]{16}")));

        assertEquals("card_number", prepaid.inputFields().get(0).fieldName());
        assertEquals(2, electroCo.getServices().size());
        assertTrue(audit.entries().get(0).contains("CREATE_SERVICE"));
    }

    @Test
    void shouldRefuseServiceWithWrongLimits() {

        assertThrows(IllegalArgumentException.class, () -> admin.addService(ADMIN, "ELECTROCO", "Broken",
                new BigDecimal("500.00"), new BigDecimal("10.00"), List.of()));
        assertEquals(List.of(), audit.entries());
    }

    @Test
    void shouldEditServiceLimits() {

        admin.editService(
                ADMIN, ELECTRICITY, "Home electricity bill", new BigDecimal("10.00"), new BigDecimal("8000.00"));

        assertEquals(new BigDecimal("8000.00"), electricity.getMaxAmount());
    }

    @Test
    void shouldDisableAndEnableService() {

        admin.setServiceActive(ADMIN, ELECTRICITY, false);
        assertFalse(electricity.isActive());

        admin.setServiceActive(ADMIN, ELECTRICITY, true);
        assertTrue(electricity.isActive());
        assertEquals(2, audit.entries().size());
    }

    @Test
    void shouldAddFieldToExistingService() {

        admin.addInputField(ADMIN, ELECTRICITY, new NewInputField("meter_number", "Meter number", true, "[0-9]{11}"));

        assertEquals(List.of("Meter number is required"), electricity.validateInput(Map.of()));
    }

    @Test
    void shouldReportUnknownBillerAndService() {

        assertThrows(CatalogItemNotFoundException.class, () -> admin.setBillerActive(ADMIN, "NOBODY", false));
        assertThrows(CatalogItemNotFoundException.class, () -> admin.setServiceActive(ADMIN, 999L, false));
    }
}
