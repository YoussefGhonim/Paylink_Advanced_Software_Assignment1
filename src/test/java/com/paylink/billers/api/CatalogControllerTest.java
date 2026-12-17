package com.paylink.billers.api;

import com.paylink.billers.application.BillInquiryService;
import com.paylink.billers.application.BillQuote;
import com.paylink.billers.application.CatalogService;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CatalogControllerTest {

    @Test
    void shouldPassInquiryToService() {

        BillInquiryService inquiryService = mock(BillInquiryService.class);
        Map<String, String> meter = Map.of("meter_number", "12345678901");
        BillQuote quote = new BillQuote(1L, "ELECTROCO",
                new BigDecimal("350.00"), new BigDecimal("2.50"), new BigDecimal("352.50"), true);
        when(inquiryService.inquire(1L, meter, null)).thenReturn(quote);

        CatalogController controller = new CatalogController(mock(CatalogService.class), inquiryService);

        assertEquals(quote, controller.inquire(new BillInquiryRequest(1L, meter, null)));
    }
}
