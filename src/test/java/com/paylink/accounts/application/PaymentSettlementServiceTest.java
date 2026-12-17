package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.infrastructure.WalletHoldRepository;
import com.paylink.accounts.infrastructure.LedgerEntryRepository;
import com.paylink.audit.application.AuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

class PaymentSettlementServiceTest {

    private WalletService walletService;
    private WalletRepository walletRepository;
    private WalletHoldRepository holdRepository;
    private LedgerEntryRepository ledgerRepository;
    private AuditService auditService;

    private PaymentSettlementService settlementService;

    private Wallet customerWallet;
    private Wallet agentWallet;
    private Wallet platformWallet;

    private WalletHold hold;

    @BeforeEach
    void setUp() {

        walletService = mock(WalletService.class);
        walletRepository = mock(WalletRepository.class);
        holdRepository = mock(WalletHoldRepository.class);
        ledgerRepository = mock(LedgerEntryRepository.class);
        auditService = mock(AuditService.class);

        settlementService = new PaymentSettlementService(
                walletService,
                walletRepository,
                holdRepository,
                ledgerRepository,
                new FeeCalculator(),
                auditService
        );

        customerWallet = createWallet(Role.CUSTOMER);
        agentWallet = createWallet(Role.AGENT);
        platformWallet = createWallet(Role.FINANCE);
        when(platformWallet.getUser().isPlatformAccount())
        .thenReturn(true);

        hold = new WalletHold(
                1L,
                101L,
                new BigDecimal("510.00")
        );
    }

    private Wallet createWallet(Role role) {

        UserAccount user = mock(UserAccount.class);
        Wallet wallet = mock(Wallet.class);

        when(user.getRole()).thenReturn(role);
        when(wallet.getUser()).thenReturn(user);

        return wallet;
    }

    private void prepareSettlement() {

        when(walletRepository.findByIdForUpdate(1L))
                .thenReturn(Optional.of(customerWallet));

        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(agentWallet));

        when(walletRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(platformWallet));

        when(holdRepository.findByPaymentId(101L))
                .thenReturn(Optional.of(hold));
    }

    @Test
    void shouldSettleAgentAssistedPayment() {

        prepareSettlement();

        FeeAllocation result =
                settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null
                );

        assertEquals(
                new BigDecimal("4.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("6.00"),
                result.platformIncome());

        verify(walletService).captureFunds(
                1L, 101L, null);

        ArgumentCaptor<LedgerEntry> captor =
                ArgumentCaptor.forClass(LedgerEntry.class);

        verify(ledgerRepository, times(2))
                .save(captor.capture());

        List<LedgerEntry> entries = captor.getAllValues();

        LedgerEntry commission = entries.get(0);
        LedgerEntry income = entries.get(1);

        assertEquals(2L, commission.getWalletId());
        assertEquals(101L, commission.getPaymentId());

        assertEquals(
                LedgerEntryType.AGENT_COMMISSION,
                commission.getEntryType());

        assertEquals(
                BalanceBucket.AVAILABLE,
                commission.getBucket());

        assertEquals(
                new BigDecimal("4.00"),
                commission.getAmount());

        assertEquals(3L, income.getWalletId());
        assertEquals(101L, income.getPaymentId());

        assertEquals(
                LedgerEntryType.FEE_INCOME,
                income.getEntryType());

        assertEquals(
                BalanceBucket.AVAILABLE,
                income.getBucket());

        assertEquals(
                new BigDecimal("6.00"),
                income.getAmount());

        verify(auditService, times(2)).recordAction(
                isNull(),
                anyString(),
                eq("WALLET"),
                anyLong(),
                anyString(),
                isNull(),
                anyString()
        );
    }

    @Test
    void shouldSettleDirectCustomerPayment() {

        prepareSettlement();

        FeeAllocation result =
                settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        null,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null
                );

        assertEquals(
                new BigDecimal("0.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("10.00"),
                result.platformIncome());

        verify(walletService).captureFunds(
                1L, 101L, null);

        ArgumentCaptor<LedgerEntry> captor =
                ArgumentCaptor.forClass(LedgerEntry.class);

        verify(ledgerRepository).save(captor.capture());

        LedgerEntry entry = captor.getValue();

        assertEquals(3L, entry.getWalletId());

        assertEquals(
                LedgerEntryType.FEE_INCOME,
                entry.getEntryType());

        assertEquals(
                new BigDecimal("10.00"),
                entry.getAmount());

        verify(walletRepository, never())
                .findByIdForUpdate(2L);
    }

    @Test
    void shouldNotSettlePaymentTwice() {

        prepareSettlement();

        hold.capture();

        LedgerEntry commission = new LedgerEntry(
                2L,
                101L,
                null,
                LedgerEntryType.AGENT_COMMISSION,
                BalanceBucket.AVAILABLE,
                new BigDecimal("4.00"),
                "Agent payment commission",
                null
        );

        LedgerEntry income = new LedgerEntry(
                3L,
                101L,
                null,
                LedgerEntryType.FEE_INCOME,
                BalanceBucket.AVAILABLE,
                new BigDecimal("6.00"),
                "PayLink fee income",
                null
        );

        when(ledgerRepository
                .findByPaymentIdOrderByCreatedAtAscIdAsc(101L))
                .thenReturn(List.of(commission, income));

        FeeAllocation result =
                settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null
                );

        assertEquals(
                new BigDecimal("4.00"),
                result.agentCommission());

        assertEquals(
                new BigDecimal("6.00"),
                result.platformIncome());

        verifyNoInteractions(walletService);

        verify(ledgerRepository, never())
                .save(any(LedgerEntry.class));

        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectReleasedHold() {

        prepareSettlement();

        hold.release();

        assertThrows(
                IllegalStateException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);
        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectIncorrectReservedAmount() {

        prepareSettlement();

        assertThrows(
                IllegalStateException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("600.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);
        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectMissingHold() {

        prepareSettlement();

        when(holdRepository.findByPaymentId(101L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);
        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectInvalidAgentWallet() {

        prepareSettlement();

        when(walletRepository.findByIdForUpdate(2L))
                .thenReturn(Optional.of(customerWallet));

        assertThrows(
                IllegalStateException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);
        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectInvalidPlatformWallet() {

        prepareSettlement();

        when(walletRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(customerWallet));

        assertThrows(
                IllegalStateException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);
        verifyNoInteractions(ledgerRepository);
        verifyNoInteractions(auditService);
    }

    @Test
    void shouldRejectIncompletePreviousSettlement() {

        prepareSettlement();

        hold.capture();

        when(ledgerRepository
                .findByPaymentIdOrderByCreatedAtAscIdAsc(101L))
                .thenReturn(List.of());

        assertThrows(
                IllegalStateException.class,
                () -> settlementService.settleSuccessfulPayment(
                        101L,
                        1L,
                        2L,
                        3L,
                        new BigDecimal("500.00"),
                        new BigDecimal("10.00"),
                        new BigDecimal("0.40"),
                        null)
        );

        verifyNoInteractions(walletService);

        verify(ledgerRepository, never())
                .save(any(LedgerEntry.class));

        verifyNoInteractions(auditService);
    }

    @Test
    void shouldLockWalletsInAscendingOrder() {

        when(walletRepository.findByIdForUpdate(10L))
                .thenReturn(Optional.of(customerWallet));

        when(walletRepository.findByIdForUpdate(3L))
                .thenReturn(Optional.of(agentWallet));

        when(walletRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.of(platformWallet));

        WalletHold differentHold = new WalletHold(
                10L,
                101L,
                new BigDecimal("510.00")
        );

        when(holdRepository.findByPaymentId(101L))
                .thenReturn(Optional.of(differentHold));

        settlementService.settleSuccessfulPayment(
                101L,
                10L,
                3L,
                7L,
                new BigDecimal("500.00"),
                new BigDecimal("10.00"),
                new BigDecimal("0.40"),
                null
        );

        InOrder order = inOrder(
                walletRepository,
                walletService
        );

        order.verify(walletRepository)
                .findByIdForUpdate(3L);

        order.verify(walletRepository)
                .findByIdForUpdate(7L);

        order.verify(walletRepository)
                .findByIdForUpdate(10L);

        order.verify(walletService)
                .captureFunds(10L, 101L, null);
    }
    @Test
void shouldSettleUsingConfiguredCommissionRate() {

    prepareSettlement();

    FeeAllocation result =
            settlementService.settleSuccessfulPayment(
                    101L,
                    1L,
                    2L,
                    3L,
                    new BigDecimal("500.00"),
                    new BigDecimal("10.00"),
                    new BigDecimal("0.25"),
                    null
            );

    assertEquals(
            new BigDecimal("2.50"),
            result.agentCommission());

    assertEquals(
            new BigDecimal("7.50"),
            result.platformIncome());

    ArgumentCaptor<LedgerEntry> captor =
            ArgumentCaptor.forClass(LedgerEntry.class);

    verify(ledgerRepository, times(2))
            .save(captor.capture());

    List<LedgerEntry> entries = captor.getAllValues();

    assertEquals(
            new BigDecimal("2.50"),
            entries.get(0).getAmount());

    assertEquals(
            new BigDecimal("7.50"),
            entries.get(1).getAmount());
}
@Test
void shouldRejectOrdinaryFinanceWallet() {

    prepareSettlement();

    Wallet financeWallet = createWallet(Role.FINANCE);

    when(walletRepository.findByIdForUpdate(3L))
            .thenReturn(Optional.of(financeWallet));

    assertThrows(
            IllegalStateException.class,
            () -> settlementService.settleSuccessfulPayment(
                    101L,
                    1L,
                    2L,
                    3L,
                    new BigDecimal("500.00"),
                    new BigDecimal("10.00"),
                    new BigDecimal("0.40"),
                    null)
    );

    verifyNoInteractions(walletService);
    verifyNoInteractions(ledgerRepository);
    verifyNoInteractions(auditService);
}
}
