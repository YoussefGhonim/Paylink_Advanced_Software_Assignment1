package com.paylink.billers.api;

import com.paylink.billers.application.AdminBillerView;
import com.paylink.billers.application.CatalogAdminService;
import com.paylink.billers.application.RecordingCatalogAudit;
import com.paylink.billers.domain.BillerCategory;
import com.paylink.billers.domain.BillerProtocol;
import com.paylink.billers.infrastructure.BillerRepository;
import com.paylink.billers.infrastructure.BillerServiceRepository;
import com.paylink.payments.api.CurrentUser;
import com.paylink.payments.api.CurrentUserProvider;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CatalogAdminControllerTest {

    @Test
    void shouldCreateBillerInTheNameOfTheLoggedInAdmin() {

        Authentication authentication = mock(Authentication.class);
        CurrentUserProvider users = mock(CurrentUserProvider.class);
        when(users.current(authentication)).thenReturn(new CurrentUser(77L, "ADMIN"));

        RecordingCatalogAudit audit = new RecordingCatalogAudit();
        CatalogAdminService service = new CatalogAdminService(
                mock(BillerRepository.class), mock(BillerServiceRepository.class), audit);
        CatalogAdminController controller = new CatalogAdminController(service, users);

        ResponseEntity<AdminBillerView> answer = controller.createBiller(
                new NewBillerRequest("NETCO", "NetCo", BillerCategory.INTERNET, BillerProtocol.BATCH_CSV),
                authentication);

        assertEquals(HttpStatus.CREATED, answer.getStatusCode());
        assertTrue(audit.entries().get(0).startsWith("77 CREATE_BILLER"));
    }
}
