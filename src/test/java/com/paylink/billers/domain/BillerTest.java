package com.paylink.billers.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BillerTest {

    @Test
    void shouldStartActiveWithItsDetails() {

        Biller biller = new Biller("ELECTROCO", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON);

        assertEquals("ELECTROCO", biller.getCode());
        assertEquals("ElectroCo", biller.getName());
        assertEquals(BillerCategory.ELECTRICITY, biller.getCategory());
        assertEquals(BillerProtocol.REST_JSON, biller.getProtocol());
        assertTrue(biller.isActive());
    }

    @Test
    void shouldRejectCodeThatIsNotCapitalLetters() {

        assertThrows(IllegalArgumentException.class, () ->
                new Biller("electro co", "ElectroCo", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON));
    }

    @Test
    void shouldRequireName() {

        assertThrows(IllegalArgumentException.class, () ->
                new Biller("ELECTROCO", " ", BillerCategory.ELECTRICITY, BillerProtocol.REST_JSON));
    }

    @Test
    void shouldBeDisabledAndEnabledAgainByAdmin() {

        Biller biller = new Biller("AQUACO", "AquaCo", BillerCategory.WATER, BillerProtocol.SOAP_XML);

        biller.disable();
        assertFalse(biller.isActive());

        biller.enable();
        assertTrue(biller.isActive());
    }

    @Test
    void shouldLetAdminEditDetailsButKeepCode() {

        Biller biller = new Biller("AQUACO", "AquaCo", BillerCategory.WATER, BillerProtocol.SOAP_XML);

        biller.edit("AquaCo Water", BillerCategory.WATER, BillerProtocol.REST_JSON);

        assertEquals("AQUACO", biller.getCode());
        assertEquals("AquaCo Water", biller.getName());
        assertEquals(BillerProtocol.REST_JSON, biller.getProtocol());
    }

    @Test
    void shouldAddServicesItOffers() {

        Biller biller = new Biller("TOPUPNET", "TopUpNet", BillerCategory.MOBILE, BillerProtocol.ASYNC_CALLBACK);

        BillerService service = biller.addService("Mobile recharge", new BigDecimal("5.00"), new BigDecimal("1000.00"));

        assertEquals(1, biller.getServices().size());
        assertEquals(biller, service.getBiller());
        assertTrue(service.isActive());
    }
}
