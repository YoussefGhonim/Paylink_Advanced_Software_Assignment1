package com.paylink.reconciliation.api;

import com.paylink.payments.api.CurrentUser;
import com.paylink.payments.api.CurrentUserProvider;
import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementFileView;
import com.paylink.reconciliation.application.SettlementService;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReconciliationControllerTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 13);

    private final SettlementService settlementService = mock(SettlementService.class);
    private final ReconciliationService reconciliationService = mock(ReconciliationService.class);
    private final CurrentUserProvider users = mock(CurrentUserProvider.class);
    private final ReconciliationController controller =
            new ReconciliationController(settlementService, reconciliationService, users);

    @Test
    void uploadIsDoneInTheNameOfTheLoggedInUser() {
        Authentication authentication = mock(Authentication.class);
        when(users.current(authentication)).thenReturn(new CurrentUser(55L, "SUPPORT"));
        SettlementFileView view = new SettlementFileView(7L, 1L, "e.csv", DAY, true, null);
        when(settlementService.receive(55L, "ELECTROCO", DAY, true, "e.csv", "PL-1,1.00,PAID")).thenReturn(view);

        ResponseEntity<SettlementFileView> answer = controller.upload("ELECTROCO", DAY, true, "e.csv",
                "PL-1,1.00,PAID", authentication);

        assertEquals(HttpStatus.CREATED, answer.getStatusCode());
        assertEquals(view, answer.getBody());
    }

    @Test
    void reportAndFilesComeFromTheReconciliationService() {
        when(reconciliationService.filesOf(DAY)).thenReturn(List.of());

        assertEquals(List.of(), controller.files(DAY));
        controller.report(7L);

        verify(reconciliationService).report(7L);
    }

    @Test
    void badInputAnswersWithTheMessage() {
        assertEquals("Unknown biller X", controller.badRequest(new IllegalArgumentException("Unknown biller X"))
                .get("error"));
    }
}
