package com.paylink.billers.infrastructure;

import com.paylink.billers.application.CatalogService;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DatabaseBillerCatalogTest {

    @Test
    void shouldAnswerPaymentFlowFromCatalog() {

        CatalogService catalogService = mock(CatalogService.class);
        when(catalogService.billerCodeOf(1L)).thenReturn(Optional.of("ELECTROCO"));

        DatabaseBillerCatalog catalog = new DatabaseBillerCatalog(catalogService);

        assertEquals(Optional.of("ELECTROCO"), catalog.findBillerCode(1L));
    }
}
