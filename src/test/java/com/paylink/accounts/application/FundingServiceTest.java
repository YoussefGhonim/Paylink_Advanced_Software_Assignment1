package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FundingServiceTest {

    private UserAccountRepository userRepository;
    private WalletRepository walletRepository;
    private WalletService walletService;
    private FundingService fundingService;

    private Wallet wallet;
    private UserAccount customer;
    private UserAccount agent;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserAccountRepository.class);
        walletRepository = mock(WalletRepository.class);
        walletService = mock(WalletService.class);

        fundingService = new FundingService(
                userRepository,
                walletRepository,
                walletService
        );

        customer = new UserAccount(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "hashedPassword"
        );

        wallet = mock(Wallet.class);
        agent = mock(UserAccount.class);
    }

    @Test
    void shouldCompleteCardTopUp() {

        BigDecimal amount = new BigDecimal("500.00");

        when(wallet.getId()).thenReturn(10L);
        when(wallet.getUser()).thenReturn(customer);

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        LedgerEntry entry = new LedgerEntry(
                10L,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                amount,
                "Simulated card top-up",
                1L,
                "CARD-001"
        );

        when(walletService.topUp(
                10L, amount, 1L,
                "Simulated card top-up", "CARD-001"))
                .thenReturn(entry);

        LedgerEntry result = fundingService.cardTopUp(
                1L, amount, true, "CARD-001");

        assertSame(entry, result);

        assertEquals(
                "CARD-001",
                result.getFundingReference());

        verify(walletService).topUp(
                10L, amount, 1L,
                "Simulated card top-up", "CARD-001");
    }

    @Test
    void shouldRejectDeclinedCardPayment() {

        assertThrows(
                IllegalStateException.class,
                () -> fundingService.cardTopUp(
                        1L,
                        new BigDecimal("500.00"),
                        false,
                        "CARD-002")
        );

        verifyNoInteractions(walletRepository);
        verifyNoInteractions(walletService);
    }

    @Test
    void shouldCompleteAgentCashTopUp() {

        BigDecimal amount = new BigDecimal("300.00");

        when(agent.getRole()).thenReturn(Role.AGENT);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(agent));

        when(wallet.getId()).thenReturn(10L);
        when(wallet.getUser()).thenReturn(customer);

        when(walletRepository.findByUserId(1L))
                .thenReturn(Optional.of(wallet));

        LedgerEntry entry = new LedgerEntry(
                10L,
                null,
                null,
                LedgerEntryType.TOP_UP,
                BalanceBucket.AVAILABLE,
                amount,
                "Agent cash top-up",
                2L,
                "CASH-001"
        );

        when(walletService.topUp(
                10L, amount, 2L,
                "Agent cash top-up", "CASH-001"))
                .thenReturn(entry);

        LedgerEntry result =
                fundingService.agentCashTopUp(
                        1L, 2L, amount, "CASH-001");

        assertSame(entry, result);

        assertEquals(
                "CASH-001",
                result.getFundingReference());

        verify(walletService).topUp(
                10L, amount, 2L,
                "Agent cash top-up", "CASH-001");
    }

    @Test
    void shouldRejectUnauthorizedAgent() {

        when(agent.getRole()).thenReturn(Role.CUSTOMER);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(agent));

        assertThrows(
                IllegalStateException.class,
                () -> fundingService.agentCashTopUp(
                        1L,
                        2L,
                        new BigDecimal("300.00"),
                        "CASH-002")
        );

        verifyNoInteractions(walletRepository);
        verifyNoInteractions(walletService);
    }

    @Test
    void shouldRejectBlockedAgent() {

        when(agent.getRole()).thenReturn(Role.AGENT);
        when(agent.isBlocked()).thenReturn(true);

        when(userRepository.findById(2L))
                .thenReturn(Optional.of(agent));

        assertThrows(
                IllegalStateException.class,
                () -> fundingService.agentCashTopUp(
                        1L,
                        2L,
                        new BigDecimal("300.00"),
                        "CASH-003")
        );

        verifyNoInteractions(walletRepository);
        verifyNoInteractions(walletService);
    }

    @Test
    void shouldRejectTopUpForMissingCustomerWallet() {

        when(walletRepository.findByUserId(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> fundingService.cardTopUp(
                        99L,
                        new BigDecimal("500.00"),
                        true,
                        "CARD-003")
        );

        verifyNoInteractions(walletService);
    }
}
