package com.paylink.accounts.api;

import com.paylink.accounts.application.FundingService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.security.CurrentAccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FundingControllerTest {

    private FundingService fundingService;
    private CurrentAccountService currentAccountService;
    private FundingController fundingController;

    private Authentication authentication;
    private UserAccount customer;
    private UserAccount agent;

    @BeforeEach
    void setUp() {

        fundingService = mock(FundingService.class);

        currentAccountService =
                mock(CurrentAccountService.class);

        authentication = mock(Authentication.class);

        customer = mock(UserAccount.class);
        agent = mock(UserAccount.class);

        when(customer.getId()).thenReturn(1L);
        when(customer.getRole()).thenReturn(Role.CUSTOMER);

        when(agent.getId()).thenReturn(2L);
        when(agent.getRole()).thenReturn(Role.AGENT);

        fundingController = new FundingController(
                fundingService,
                currentAccountService,
                true
        );
    }

    @Test
    void shouldAllowCustomerCardTopUp() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-001"
        );

        LedgerEntry entry = new LedgerEntry(
                10L,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                new BigDecimal("500.00"),
                "Simulated card top-up",
                1L
        );

        when(fundingService.cardTopUp(
                1L,
                request.amount(),
                true,
                "CARD-001"
        )).thenReturn(entry);

        LedgerEntryResponse response =
                fundingController.cardTopUp(
                        request, authentication);

        assertEquals(new BigDecimal("500.00"),
                response.amount());

        assertEquals(LedgerEntryType.TOP_UP,
                response.entryType());

        assertEquals(BalanceBucket.AVAILABLE,
                response.bucket());

        verify(fundingService).cardTopUp(
                1L,
                request.amount(),
                true,
                "CARD-001"
        );
    }

    @Test
    void shouldAllowAgentCashTopUp() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(agent);

        CashTopUpRequest request = new CashTopUpRequest(
                1L,
                new BigDecimal("1000.00"),
                "CASH-001"
        );

        LedgerEntry entry = new LedgerEntry(
                10L,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                new BigDecimal("1000.00"),
                "Agent cash top-up",
                2L
        );

        when(fundingService.agentCashTopUp(
                1L,
                2L,
                request.amount(),
                "CASH-001"
        )).thenReturn(entry);

        LedgerEntryResponse response =
                fundingController.cashTopUp(
                        request, authentication);

        assertEquals(new BigDecimal("1000.00"),
                response.amount());

        assertEquals(LedgerEntryType.TOP_UP,
                response.entryType());

        verify(fundingService).agentCashTopUp(
                1L,
                2L,
                request.amount(),
                "CASH-001"
        );
    }

    @Test
    void shouldRejectAgentCardTopUp() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(agent);

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-002"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> fundingController.cardTopUp(
                        request, authentication)
        );

        verifyNoInteractions(fundingService);
    }

    @Test
    void shouldRejectCustomerCashTopUp() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        CashTopUpRequest request = new CashTopUpRequest(
                1L,
                new BigDecimal("500.00"),
                "CASH-002"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> fundingController.cashTopUp(
                        request, authentication)
        );

        verifyNoInteractions(fundingService);
    }

    @Test
    void shouldRejectUnauthenticatedCardTopUp() {

        when(currentAccountService.getCurrentAccount(null))
                .thenThrow(new AccessDeniedException(
                        "Authentication is required"));

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-003"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> fundingController.cardTopUp(
                        request, null)
        );

        verifyNoInteractions(fundingService);
    }

    @Test
    void shouldUseServerSideCardApproval() {

        fundingController = new FundingController(
                fundingService,
                currentAccountService,
                false
        );

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-004"
        );

        when(fundingService.cardTopUp(
                1L,
                request.amount(),
                false,
                "CARD-004"
        )).thenThrow(new IllegalStateException(
                "Simulated card payment declined"));

        assertThrows(
                IllegalStateException.class,
                () -> fundingController.cardTopUp(
                        request, authentication)
        );

        verify(fundingService).cardTopUp(
                1L,
                request.amount(),
                false,
                "CARD-004"
        );
    }

    @Test
    void shouldRejectBlockedAccount() {

        when(currentAccountService.getCurrentAccount(
                authentication))
                .thenThrow(new AccessDeniedException(
                        "Account is blocked"));

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-005"
        );

        assertThrows(
                AccessDeniedException.class,
                () -> fundingController.cardTopUp(
                        request, authentication)
        );

        verifyNoInteractions(fundingService);
    }

    @Test
    void shouldPropagateFundingReferenceConflict() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        CardTopUpRequest request = new CardTopUpRequest(
                new BigDecimal("500.00"),
                "CARD-006"
        );

        when(fundingService.cardTopUp(
                1L,
                request.amount(),
                true,
                "CARD-006"
        )).thenThrow(new IllegalStateException(
                "Funding reference already used"));

        assertThrows(
                IllegalStateException.class,
                () -> fundingController.cardTopUp(
                        request, authentication)
        );
    }
}
