package com.paylink.accounts.api;

import com.paylink.accounts.application.WalletBalance;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.LedgerEntryType;
import com.paylink.accounts.domain.BalanceBucket;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.security.CurrentAccountService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WalletControllerTest {

    private WalletService walletService;
    private WalletRepository walletRepository;
    private CurrentAccountService currentAccountService;

    private WalletController walletController;

    private Authentication authentication;
    private UserAccount customer;
    private Wallet wallet;

    @BeforeEach
    void setUp() {

        walletService = mock(WalletService.class);
        walletRepository = mock(WalletRepository.class);
        currentAccountService = mock(CurrentAccountService.class);

        authentication = mock(Authentication.class);
        customer = mock(UserAccount.class);
        wallet = mock(Wallet.class);

        walletController = new WalletController(
                walletService,
                walletRepository,
                currentAccountService
        );

        when(customer.getId()).thenReturn(1L);
        when(customer.getRole()).thenReturn(Role.CUSTOMER);

        when(wallet.getId()).thenReturn(10L);

        when(currentAccountService.getCurrentAccount(
                authentication)).thenReturn(customer);

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));
    }

    @Test
    void shouldReturnCustomerWalletBalance() {

        WalletBalance balance = new WalletBalance(
                10L,
                "EGP",
                new BigDecimal("700.00"),
                new BigDecimal("300.00")
        );

        when(walletService.getBalance(10L))
                .thenReturn(balance);

        WalletBalanceResponse response =
                walletController.getBalance(authentication);

        assertEquals(10L, response.walletId());
        assertEquals("EGP", response.currency());

        assertEquals(new BigDecimal("700.00"),
                response.availableBalance());

        assertEquals(new BigDecimal("300.00"),
                response.heldBalance());

        assertEquals(new BigDecimal("1000.00"),
                response.totalBalance());

        verify(walletService).getBalance(10L);
    }

    @Test
    void shouldReturnCustomerTransactionHistory() {

        LedgerEntry entry = new LedgerEntry(
                10L,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                new BigDecimal("500.00"),
                "Card top-up",
                1L
        );

        when(walletService.getTransactionHistory(10L))
                .thenReturn(List.of(entry));

        List<LedgerEntryResponse> response =
                walletController.getHistory(authentication);

        assertEquals(1, response.size());

        assertEquals(LedgerEntryType.TOP_UP,
                response.get(0).entryType());

        assertEquals(BalanceBucket.AVAILABLE,
                response.get(0).bucket());

        assertEquals(new BigDecimal("500.00"),
                response.get(0).amount());

        verify(walletService).getTransactionHistory(10L);
    }

    @Test
    void shouldReturnEmptyTransactionHistory() {

        when(walletService.getTransactionHistory(10L))
                .thenReturn(List.of());

        List<LedgerEntryResponse> response =
                walletController.getHistory(authentication);

        assertTrue(response.isEmpty());
    }

    @Test
    void shouldUseAuthenticatedCustomerWalletOnly() {

        WalletBalance balance = new WalletBalance(
                10L,
                "EGP",
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        when(walletService.getBalance(10L))
                .thenReturn(balance);

        walletController.getBalance(authentication);

        verify(currentAccountService)
                .getCurrentAccount(authentication);

        verify(walletRepository).findByUserId(1L);

        verify(walletService).getBalance(10L);

        verifyNoMoreInteractions(walletRepository);
        verifyNoMoreInteractions(walletService);
    }

    @Test
    void shouldRejectMissingCustomerWallet() {

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletController.getBalance(authentication)
        );

        verifyNoInteractions(walletService);
    }

    @Test
    void shouldRejectNonCustomerAccount() {

        when(customer.getRole()).thenReturn(Role.AGENT);

        assertThrows(
                AccessDeniedException.class,
                () -> walletController.getBalance(authentication)
        );

        verifyNoInteractions(walletRepository);
        verifyNoInteractions(walletService);
    }

    @Test
    void shouldRejectUnauthenticatedAccount() {

        when(currentAccountService.getCurrentAccount(null))
                .thenThrow(new AccessDeniedException(
                        "Authentication is required"));

        assertThrows(
                AccessDeniedException.class,
                () -> walletController.getBalance(null)
        );

        verifyNoInteractions(walletRepository);
        verifyNoInteractions(walletService);
    }

    @Test
    void shouldRejectMissingWalletForHistory() {

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletController.getHistory(authentication)
        );

        verifyNoInteractions(walletService);
    }
}
