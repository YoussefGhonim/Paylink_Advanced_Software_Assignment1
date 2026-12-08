package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.audit.application.AuditService;
import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;

class WalletServiceTest {

    private WalletRepository walletRepository;
    private LedgerEntryRepository ledgerRepository;
    private WalletHoldRepository holdRepository;
    private AuditService auditService;

    private WalletService walletService;
    private UserAccount customer;
    private Wallet wallet;
    private EntityManager entityManager;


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
        entityManager = mock(EntityManager.class);

ReflectionTestUtils.setField(
        walletService,
        "entityManager",
        entityManager);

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
    @Test
void shouldCalculateWalletBalance() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.AVAILABLE))
            .thenReturn(new BigDecimal("700.00"));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("300.00"));

    WalletBalance balance =
            walletService.getBalance(1L);

    assertEquals(1L, balance.walletId());

    assertEquals("EGP", balance.currency());

    assertEquals(
            new BigDecimal("700.00"),
            balance.availableBalance());

    assertEquals(
            new BigDecimal("300.00"),
            balance.heldBalance());

    assertEquals(
            new BigDecimal("1000.00"),
            balance.totalBalance());

    verify(walletRepository).findByIdForUpdate(1L);
}

@Test
void shouldReturnZeroBalanceForNewWallet() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.AVAILABLE))
            .thenReturn(BigDecimal.ZERO);

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(BigDecimal.ZERO);

    WalletBalance balance =
            walletService.getBalance(1L);

    assertEquals(
            BigDecimal.ZERO,
            balance.availableBalance());

    assertEquals(
            BigDecimal.ZERO,
            balance.heldBalance());

    assertEquals(
            BigDecimal.ZERO,
            balance.totalBalance());
}

@Test
void shouldRejectBalanceForMissingWallet() {

    when(walletRepository.findByIdForUpdate(99L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.getBalance(99L)
    );

    verifyNoInteractions(ledgerRepository);
}

@Test
void shouldReturnTransactionHistory() {

    LedgerEntry entry = new LedgerEntry(
            1L,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            new BigDecimal("500.00"),
            "Card top-up",
            1L
    );

    when(walletRepository.existsById(1L))
            .thenReturn(true);

    when(ledgerRepository
            .findByWalletIdOrderByCreatedAtDescIdDesc(1L))
            .thenReturn(List.of(entry));

    List<LedgerEntry> history =
            walletService.getTransactionHistory(1L);

    assertEquals(1, history.size());

    assertEquals(
            new BigDecimal("500.00"),
            history.get(0).getAmount());

    verify(ledgerRepository)
            .findByWalletIdOrderByCreatedAtDescIdDesc(1L);
}

@Test
void shouldRejectHistoryForMissingWallet() {

    when(walletRepository.existsById(99L))
            .thenReturn(false);

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.getTransactionHistory(99L)
    );

    verifyNoInteractions(ledgerRepository);
}
 @Test
void shouldHoldFundsSuccessfully() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.empty());

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.AVAILABLE))
            .thenReturn(new BigDecimal("1000.00"));

    when(holdRepository.save(any(WalletHold.class)))
            .thenAnswer(invocation ->
                    invocation.getArgument(0));

    WalletHold hold = walletService.holdFunds(
            1L,
            100L,
            new BigDecimal("300.00"),
            1L
    );

    assertEquals(1L, hold.getWalletId());
    assertEquals(100L, hold.getPaymentId());

    assertEquals(
            new BigDecimal("300.00"),
            hold.getAmount());

    assertEquals(
            HoldStatus.ACTIVE,
            hold.getStatus());

    ArgumentCaptor<LedgerEntry> captor =
            ArgumentCaptor.forClass(LedgerEntry.class);

    verify(ledgerRepository, times(2))
            .save(captor.capture());

    List<LedgerEntry> entries =
            captor.getAllValues();

    assertEquals(
            BalanceBucket.AVAILABLE,
            entries.get(0).getBucket());

    assertEquals(
            new BigDecimal("-300.00"),
            entries.get(0).getAmount());

    assertEquals(
            BalanceBucket.HELD,
            entries.get(1).getBucket());

    assertEquals(
            new BigDecimal("300.00"),
            entries.get(1).getAmount());

    assertEquals(
            LedgerEntryType.HOLD,
            entries.get(0).getEntryType());

    assertEquals(
            LedgerEntryType.HOLD,
            entries.get(1).getEntryType());

    verify(auditService).recordAction(
            eq(1L),
            eq("HOLD_FUNDS"),
            eq("WALLET"),
            eq(1L),
            anyString(),
            isNull(),
            anyString()
    );
}
@Test
void shouldRejectHoldWithInsufficientFunds() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.empty());

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.AVAILABLE))
            .thenReturn(new BigDecimal("200.00"));

    assertThrows(
        InsufficientFundsException.class,
            () -> walletService.holdFunds(
                    1L,
                    100L,
                    new BigDecimal("300.00"),
                    1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRejectHoldForBlockedCustomer() {

    customer.block();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalStateException.class,
            () -> walletService.holdFunds(
                    1L,
                    100L,
                    new BigDecimal("300.00"),
                    1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldNotCreateDuplicateHold() {

    WalletHold existingHold = new WalletHold(
            1L,
            100L,
            new BigDecimal("300.00")
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(existingHold));

    WalletHold result = walletService.holdFunds(
            1L,
            100L,
            new BigDecimal("300.00"),
            1L
    );

    assertSame(existingHold, result);

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectDuplicateHoldWithDifferentAmount() {

    WalletHold existingHold = new WalletHold(
            1L,
            100L,
            new BigDecimal("300.00")
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(existingHold));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.holdFunds(
                    1L,
                    100L,
                    new BigDecimal("500.00"),
                    1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectNegativeHoldAmount() {

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.holdFunds(
                    1L,
                    100L,
                    new BigDecimal("-300.00"),
                    1L)
    );

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(holdRepository);
    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldCaptureFundsSuccessfully() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("300.00"));

    WalletHold result =
            walletService.captureFunds(1L, 100L, 1L);

    assertEquals(
            HoldStatus.CAPTURED,
            result.getStatus());

    assertNotNull(result.getClosedAt());

    ArgumentCaptor<LedgerEntry> captor =
            ArgumentCaptor.forClass(LedgerEntry.class);

    verify(ledgerRepository).save(captor.capture());

    LedgerEntry entry = captor.getValue();

    assertEquals(
            LedgerEntryType.CAPTURE,
            entry.getEntryType());

    assertEquals(
            BalanceBucket.HELD,
            entry.getBucket());

    assertEquals(
            new BigDecimal("-300.00"),
            entry.getAmount());

    verify(holdRepository).save(hold);

    verify(auditService).recordAction(
            eq(1L),
            eq("CAPTURE_FUNDS"),
            eq("WALLET"),
            eq(1L),
            anyString(),
            anyString(),
            anyString()
    );
}
@Test
void shouldReleaseFundsSuccessfully() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("300.00"));

    WalletHold result =
            walletService.releaseFunds(1L, 100L, 1L);

    assertEquals(
            HoldStatus.RELEASED,
            result.getStatus());

    assertNotNull(result.getClosedAt());

    ArgumentCaptor<LedgerEntry> captor =
            ArgumentCaptor.forClass(LedgerEntry.class);

    verify(ledgerRepository, times(2))
            .save(captor.capture());

    List<LedgerEntry> entries =
            captor.getAllValues();

    assertEquals(
            BalanceBucket.HELD,
            entries.get(0).getBucket());

    assertEquals(
            new BigDecimal("-300.00"),
            entries.get(0).getAmount());

    assertEquals(
            BalanceBucket.AVAILABLE,
            entries.get(1).getBucket());

    assertEquals(
            new BigDecimal("300.00"),
            entries.get(1).getAmount());

    assertEquals(
            LedgerEntryType.RELEASE,
            entries.get(0).getEntryType());

    assertEquals(
            LedgerEntryType.RELEASE,
            entries.get(1).getEntryType());

    verify(holdRepository).save(hold);

    verify(auditService).recordAction(
            eq(1L),
            eq("RELEASE_FUNDS"),
            eq("WALLET"),
            eq(1L),
            anyString(),
            anyString(),
            anyString()
    );
}
@Test
void shouldNotCaptureFundsTwice() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    hold.capture();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    WalletHold result =
            walletService.captureFunds(1L, 100L, 1L);

    assertSame(hold, result);

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldNotReleaseFundsTwice() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    hold.release();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    WalletHold result =
            walletService.releaseFunds(1L, 100L, 1L);

    assertSame(hold, result);

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectCaptureAfterRelease() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    hold.release();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.captureFunds(
                    1L, 100L, 1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectReleaseAfterCapture() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    hold.capture();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.releaseFunds(
                    1L, 100L, 1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectCaptureForMissingHold() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(999L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.captureFunds(
                    1L, 999L, 1L)
    );

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectCaptureWithInsufficientHeldBalance() {

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("100.00"));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.captureFunds(
                    1L, 100L, 1L)
    );

    assertEquals(HoldStatus.ACTIVE, hold.getStatus());

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldTopUpWithFundingReference() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.empty());

    when(ledgerRepository.save(any(LedgerEntry.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

    LedgerEntry result = walletService.topUp(
            1L,
            new BigDecimal("500.00"),
            1L,
            "Simulated card top-up",
            "CARD-001"
    );

    assertEquals(
            "CARD-001",
            result.getFundingReference());

    assertEquals(
            new BigDecimal("500.00"),
            result.getAmount());

    assertEquals(
            LedgerEntryType.TOP_UP,
            result.getEntryType());

    verify(ledgerRepository).save(any(LedgerEntry.class));

    verify(auditService).recordAction(
            eq(1L),
            eq("WALLET_TOP_UP"),
            eq("WALLET"),
            eq(1L),
            eq("Simulated card top-up"),
            isNull(),
            anyString()
    );
}
@Test
void shouldNotCreditDuplicateFundingReference() {

    LedgerEntry existingEntry = new LedgerEntry(
            1L,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            new BigDecimal("500.00"),
            "Simulated card top-up",
            1L,
            "CARD-001"
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.of(existingEntry));

    LedgerEntry result = walletService.topUp(
            1L,
            new BigDecimal("500.00"),
            1L,
            "Simulated card top-up",
            "CARD-001"
    );

    assertSame(existingEntry, result);

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRejectFundingReferenceWithDifferentAmount() {

    LedgerEntry existingEntry = new LedgerEntry(
            1L,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            new BigDecimal("500.00"),
            "Simulated card top-up",
            1L,
            "CARD-001"
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.of(existingEntry));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("800.00"),
                    1L,
                    "Simulated card top-up",
                    "CARD-001")
    );

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRejectFundingReferenceForDifferentWallet() {

    LedgerEntry existingEntry = new LedgerEntry(
            2L,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            new BigDecimal("500.00"),
            "Simulated card top-up",
            1L,
            "CARD-001"
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.of(existingEntry));

    assertThrows(
            IllegalStateException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("500.00"),
                    1L,
                    "Simulated card top-up",
                    "CARD-001")
    );

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRejectMissingFundingReference() {

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("500.00"),
                    1L,
                    "Simulated card top-up",
                    null)
    );

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectEmptyFundingReference() {

    assertThrows(
            IllegalArgumentException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("500.00"),
                    1L,
                    "Simulated card top-up",
                    "")
    );

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectReferencedTopUpForBlockedCustomer() {

    customer.block();

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalStateException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("500.00"),
                    1L,
                    "Simulated card top-up",
                    "CARD-001")
    );

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRejectSuspendedCustomerTopUp() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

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
}@Test
void shouldRejectReferencedTopUpForSuspendedCustomer() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalStateException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("500.00"),
                    1L,
                    "Simulated card top-up",
                    "CARD-001")
    );

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}@Test
void shouldRejectHoldForSuspendedCustomer() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalStateException.class,
            () -> walletService.holdFunds(
                    1L,
                    100L,
                    new BigDecimal("300.00"),
                    1L)
    );

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}@Test
void shouldAllowHoldAfterSuspensionExpires() {

    ReflectionTestUtils.setField(
        customer,
        "suspendedUntil",
        LocalDateTime.now().minusMinutes(1));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.empty());

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.AVAILABLE))
            .thenReturn(new BigDecimal("1000.00"));

    when(holdRepository.save(any(WalletHold.class)))
            .thenAnswer(invocation ->
                    invocation.getArgument(0));

    WalletHold hold = walletService.holdFunds(
            1L,
            100L,
            new BigDecimal("300.00"),
            1L
    );

    assertEquals(HoldStatus.ACTIVE, hold.getStatus());

    verify(ledgerRepository, times(2))
            .save(any(LedgerEntry.class));
}@Test
void shouldAllowCaptureDuringSuspension() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("300.00"));

    WalletHold result =
            walletService.captureFunds(1L, 100L, 1L);

    assertEquals(
            HoldStatus.CAPTURED,
            result.getStatus());

    verify(holdRepository).save(hold);

    verify(ledgerRepository)
            .save(any(LedgerEntry.class));
}@Test
void shouldAllowReleaseDuringSuspension() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    WalletHold hold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(hold));

    when(ledgerRepository.calculateBalance(
            1L, BalanceBucket.HELD))
            .thenReturn(new BigDecimal("300.00"));

    WalletHold result =
            walletService.releaseFunds(1L, 100L, 1L);

    assertEquals(
            HoldStatus.RELEASED,
            result.getStatus());

    verify(holdRepository).save(hold);

    verify(ledgerRepository, times(2))
            .save(any(LedgerEntry.class));
}@Test
void shouldReturnExistingHoldDuringSuspension() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    WalletHold existingHold = new WalletHold(
            1L, 100L, new BigDecimal("300.00"));

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(holdRepository.findByPaymentId(100L))
            .thenReturn(Optional.of(existingHold));

    WalletHold result = walletService.holdFunds(
            1L,
            100L,
            new BigDecimal("300.00"),
            1L
    );

    assertSame(existingHold, result);

    verify(holdRepository, never())
            .save(any(WalletHold.class));

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}@Test
void shouldReturnExistingTopUpDuringSuspension() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    LedgerEntry existingEntry = new LedgerEntry(
            1L,
            null,
            null,
            LedgerEntryType.TOP_UP,
            BalanceBucket.AVAILABLE,
            new BigDecimal("500.00"),
            "Simulated card top-up",
            1L,
            "CARD-001"
    );

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.findByFundingReference("CARD-001"))
            .thenReturn(Optional.of(existingEntry));

    LedgerEntry result = walletService.topUp(
            1L,
            new BigDecimal("500.00"),
            1L,
            "Simulated card top-up",
            "CARD-001"
    );

    assertSame(existingEntry, result);

    verify(ledgerRepository, never())
            .save(any(LedgerEntry.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldRefreshCustomerAfterLockingWallet() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    when(ledgerRepository.save(any(LedgerEntry.class)))
            .thenAnswer(invocation ->
                    invocation.getArgument(0));

    walletService.topUp(
            1L,
            new BigDecimal("100.00"),
            1L,
            "Card top-up");

    var order = inOrder(
            walletRepository,
            entityManager,
            ledgerRepository);

    order.verify(walletRepository)
            .findByIdForUpdate(1L);

    order.verify(entityManager)
            .refresh(customer);

    order.verify(ledgerRepository)
            .save(any(LedgerEntry.class));
}
@Test
void shouldRejectTopUpWhenRefreshRevealsSuspension() {

    when(walletRepository.findByIdForUpdate(1L))
            .thenReturn(Optional.of(wallet));

    doAnswer(invocation -> {

        customer.suspendUntil(
                LocalDateTime.now().plusMinutes(10));

        return null;

    }).when(entityManager).refresh(customer);

    assertThrows(
            IllegalStateException.class,
            () -> walletService.topUp(
                    1L,
                    new BigDecimal("100.00"),
                    1L,
                    "Card top-up"));

    verify(entityManager).refresh(customer);

    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
}
