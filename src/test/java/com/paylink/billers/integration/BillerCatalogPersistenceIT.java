package com.paylink.billers.integration;

import com.paylink.billers.application.BillerView;
import com.paylink.billers.application.CatalogService;
import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.domain.BillerService;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.payments.application.port.BillerCatalog;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Runs against a real PostgreSQL database (integration profile).
 * Checks migration V20, the catalog entities and the link to the payment
 * flow. Every test is rolled back afterwards (@Transactional).
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class BillerCatalogPersistenceIT {

    @Autowired
    private BillerRepository billerRepository;

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private BillerCatalog billerCatalog;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldSeedThreeBillersWithDifferentFormats() {

        assertEquals(BillerProtocol.REST_JSON, billerRepository.findByCode("ELECTROCO").orElseThrow().getProtocol());
        assertEquals(BillerProtocol.SOAP_XML, billerRepository.findByCode("AQUACO").orElseThrow().getProtocol());
        assertEquals(BillerProtocol.ASYNC_CALLBACK,
                billerRepository.findByCode("TOPUPNET").orElseThrow().getProtocol());
    }

    @Test
    void shouldGivePaymentFlowTheBillerOfAService() {

        Long electricityService = electricityService().getId();

        assertEquals(Optional.of("ELECTROCO"), billerCatalog.findBillerCode(electricityService));
    }

    @Test
    void shouldStopOfferingServiceOnceDisabled() {

        BillerService electricity = electricityService();
        electricity.disable();
        entityManager.flush();

        assertEquals(Optional.empty(), billerCatalog.findBillerCode(electricity.getId()));

        boolean stillInCatalog = catalogService.customerCatalog().stream()
                .map(BillerView::code)
                .anyMatch("ELECTROCO"::equals);
        assertFalse(stillInCatalog);
    }

    @Test
    void shouldSaveNewBillerWithServicesAndFields() {

        Biller netCo = new Biller("NETCO", "NetCo", BillerCategory.INTERNET, BillerProtocol.BATCH_CSV);
        BillerService internet = netCo.addService("Home internet", new BigDecimal("50.00"), new BigDecimal("2000.00"));
        internet.addInputField("landline_number", "Landline number", true, "0[0-9]{9}");

        billerRepository.saveAndFlush(netCo);
        entityManager.clear();

        Biller loaded = billerRepository.findByCode("NETCO").orElseThrow();
        BillerService loadedService = loaded.getServices().get(0);

        assertEquals("Home internet", loadedService.getName());
        assertEquals(List.of(), loadedService.validateInput(Map.of("landline_number", "0223456789")));
    }

    @Test
    void shouldRefuseFeeRuleForServiceThatDoesNotExist() {

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "INSERT INTO fee_rules (service_id, fee_type, fixed_amount) VALUES (987654, 'FIXED', 1.00)"));
    }

    private BillerService electricityService() {

        return billerRepository.findByCode("ELECTROCO").orElseThrow().getServices().stream()
                .filter(service -> service.getName().equals("Home electricity bill"))
                .findFirst()
                .orElseThrow();
    }
}
