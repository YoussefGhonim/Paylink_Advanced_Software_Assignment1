package com.paylink.accounts.api;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.AccountStatus;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.security.CurrentAccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountManagementControllerTest {

    private AccountService accountService;
    private CurrentAccountService currentAccountService;

    private AccountManagementController controller;

    private Authentication authentication;

    private UserAccount customer;
    private UserAccount admin;
    private UserAccount support;

    @BeforeEach
    void setUp() {

        accountService = mock(AccountService.class);

        currentAccountService =
                mock(CurrentAccountService.class);

        authentication = mock(Authentication.class);

        controller = new AccountManagementController(
                accountService,
                currentAccountService
        );

        customer = new UserAccount(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "hashedPassword"
        );

        admin = mock(UserAccount.class);
        support = mock(UserAccount.class);

        when(admin.getId()).thenReturn(2L);
        when(admin.getRole()).thenReturn(Role.ADMIN);

        when(support.getId()).thenReturn(3L);
        when(support.getRole()).thenReturn(Role.SUPPORT);
    }

    @Test
    void shouldAllowAdminToVerifyCustomer() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(admin);

        customer.verify();

        when(accountService.verifyCustomer(1L, 2L))
                .thenReturn(customer);

        CustomerResponse response =
                controller.verifyCustomer(
                        1L, authentication);

        assertEquals(
                VerificationLevel.VERIFIED,
                response.verificationLevel()
        );

        verify(accountService)
                .verifyCustomer(1L, 2L);
    }

    @Test
    void shouldAllowSupportToBlockCustomer() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(support);

        customer.block();

        AccountStatusRequest request =
                new AccountStatusRequest(
                        "Suspicious account activity");

        when(accountService.blockCustomer(
                1L, 3L, request.reason()
        )).thenReturn(customer);

        CustomerResponse response =
                controller.blockCustomer(
                        1L, request, authentication);

        assertEquals(
                AccountStatus.BLOCKED,
                response.status()
        );

        verify(accountService).blockCustomer(
                1L, 3L, request.reason());
    }

    @Test
    void shouldAllowSupportToUnblockCustomer() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(support);

        customer.block();
        customer.unblock();

        AccountStatusRequest request =
                new AccountStatusRequest(
                        "Investigation completed");

        when(accountService.unblockCustomer(
                1L, 3L, request.reason()
        )).thenReturn(customer);

        CustomerResponse response =
                controller.unblockCustomer(
                        1L, request, authentication);

        assertEquals(
                AccountStatus.ACTIVE,
                response.status()
        );

        verify(accountService).unblockCustomer(
                1L, 3L, request.reason());
    }

    @Test
    void shouldPreventCustomerFromVerifyingAccounts() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        assertThrows(
                AccessDeniedException.class,
                () -> controller.verifyCustomer(
                        1L, authentication)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldPreventSupportFromVerifyingAccounts() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(support);

        assertThrows(
                AccessDeniedException.class,
                () -> controller.verifyCustomer(
                        1L, authentication)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldPreventCustomerFromBlockingAccounts() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        AccountStatusRequest request =
                new AccountStatusRequest("Test reason");

        assertThrows(
                AccessDeniedException.class,
                () -> controller.blockCustomer(
                        1L, request, authentication)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldPreventAdminFromUnblockingAccounts() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(admin);

        AccountStatusRequest request =
                new AccountStatusRequest("Test reason");

        assertThrows(
                AccessDeniedException.class,
                () -> controller.unblockCustomer(
                        1L, request, authentication)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldRejectUnauthenticatedRequest() {

        when(currentAccountService.getCurrentAccount(null))
                .thenThrow(new AccessDeniedException(
                        "Authentication is required"));

        assertThrows(
                AccessDeniedException.class,
                () -> controller.verifyCustomer(1L, null)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldRejectBlockedEmployee() {

        when(currentAccountService.getCurrentAccount(
                authentication))
                .thenThrow(new AccessDeniedException(
                        "Account is blocked"));

        AccountStatusRequest request =
                new AccountStatusRequest("Test reason");

        assertThrows(
                AccessDeniedException.class,
                () -> controller.blockCustomer(
                        1L, request, authentication)
        );

        verifyNoInteractions(accountService);
    }

    @Test
    void shouldPropagateMissingCustomerError() {

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(admin);

        when(accountService.verifyCustomer(99L, 2L))
                .thenThrow(new IllegalArgumentException(
                        "Customer not found"));

        assertThrows(
                IllegalArgumentException.class,
                () -> controller.verifyCustomer(
                        99L, authentication)
        );
    }
}
