package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.audit.application.AuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WalletServiceTest {

    private WalletRepository walletRepository;
    private LedgerEntryRepository ledgerRepository;
    private WalletHoldRepository holdRepository;
    private AuditService auditService;

    private WalletService walletService;
    private UserAccount customer;
    private Wallet wallet;

    @BeforeEach
    void setUp() {

        walletRepository = mock(WalletRepository.class);
        ledgerRepository = mock(LedgerEntryRepository.class);
        holdRepository = mock(WalletHoldRepository.class);
        auditService = mock(AuditService.class);

        walletService = new WalletService(
                walletRepository,
                ledgerRepository,
                holdRepository,
                auditService
        );

        customer = new UserAccount(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "hashedPassword"
        );

        wallet = new Wallet(customer);
    }

    @Test
    void shouldTopUpWalletSuccessfully() {

        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        when(ledgerRepository.save(any(LedgerEntry.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));

        LedgerEntry entry = walletService.topUp(
                1L,
                new BigDecimal("500.00"),
                1L,
                "Card top-up"
        );

        assertEquals(1L, entry.getWalletId());

        assertEquals(
                new BigDecimal("500.00"),
                entry.getAmount());

        assertEquals(
                LedgerEntryType.TOP_UP,
                entry.getEntryType());

        assertEquals(
                BalanceBucket.AVAILABLE,
                entry.getBucket());

        assertEquals(1L, entry.getCreatedBy());

        assertEquals("Card top-up", entry.getReason());

        assertNull(entry.getPaymentId());
        assertNull(entry.getHoldId());

        verify(walletRepository).findByIdForUpdate(1L);

        verify(ledgerRepository)
                .save(any(LedgerEntry.class));

        verify(auditService).recordAction(
                eq(1L),
                eq("WALLET_TOP_UP"),
                eq("WALLET"),
                eq(1L),
                eq("Card top-up"),
                isNull(),
                anyString()
        );
    }

    @Test
    void shouldRejectNegativeTopUp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.topUp(
                        1L,
                        new BigDecimal("-100.00"),
                        1L,
                        "Card top-up")
        );

        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectZeroTopUp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.topUp(
                        1L,
                        BigDecimal.ZERO,
                        1L,
                        "Card top-up")
        );

        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectMissingWallet() {

        when(walletRepository.findByIdForUpdate(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.topUp(
                        99L,
                        new BigDecimal("500.00"),
                        1L,
                        "Card top-up")
        );

        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectBlockedCustomerTopUp() {

        customer.block();

        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(wallet));

        assertThrows(
                IllegalStateException.class,
                () -> walletService.topUp(
                        1L,
                        new BigDecimal("500.00"),
                        1L,
                        "Card top-up")
        );

        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectInvalidDecimalAmount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> walletService.topUp(
                        1L,
                        new BigDecimal("100.555"),
                        1L,
                        "Card top-up")
        );

        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }
}
