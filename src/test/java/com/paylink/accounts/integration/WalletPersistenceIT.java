package com.paylink.accounts.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.application.WalletBalance;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.WalletHold;
import com.paylink.accounts.domain.HoldStatus;
import com.paylink.accounts.infrastructure.WalletRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class WalletPersistenceIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private EntityManager entityManager;

    private Long customerId;
    private Long walletId;

    private static final Long PAYMENT_ID = 900001L;

    @BeforeEach
    void setUp() {

        UserAccount customer = accountService.registerCustomer(
                "Wallet Integration Customer",
                "01099999993",
                "30301011234569",
                "TestPass123"
        );

        customerId = customer.getId();

        Wallet wallet = walletRepository
                .findByUserId(customerId)
                .orElseThrow();

        walletId = wallet.getId();

        flushAndClear();
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private void topUp(String amount) {

        walletService.topUp(
                walletId,
                new BigDecimal(amount),
                customerId,
                "Integration test top-up",
                "IT-FUNDING-001"
        );

        flushAndClear();
    }

    private void holdFunds(String amount) {

        walletService.holdFunds(
                walletId,
                PAYMENT_ID,
                new BigDecimal(amount),
                customerId
        );

        flushAndClear();
    }

    private void assertBalance(
            String expectedAvailable,
            String expectedHeld
    ) {

        WalletBalance balance =
                walletService.getBalance(walletId);

        assertEquals(
                0,
                new BigDecimal(expectedAvailable)
                        .compareTo(balance.availableBalance())
        );

        assertEquals(
                0,
                new BigDecimal(expectedHeld)
                        .compareTo(balance.heldBalance())
        );
    }

    @Test
    void shouldStartWithZeroBalance() {

        assertBalance("0.00", "0.00");
    }

    @Test
    void shouldPersistTopUp() {

        topUp("1000.00");

        assertBalance("1000.00", "0.00");

        assertEquals(
                1,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldPersistHeldFunds() {

        topUp("1000.00");

        holdFunds("300.00");

        assertBalance("700.00", "300.00");

        assertEquals(
                3,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldPersistCapturedFunds() {

        topUp("1000.00");

        holdFunds("300.00");

        WalletHold hold = walletService.captureFunds(
                walletId,
                PAYMENT_ID,
                customerId
        );

        flushAndClear();

        assertEquals(HoldStatus.CAPTURED, hold.getStatus());

        assertBalance("700.00", "0.00");

        assertEquals(
                4,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldPersistReleasedFunds() {

        topUp("1000.00");

        holdFunds("300.00");

        WalletHold hold = walletService.releaseFunds(
                walletId,
                PAYMENT_ID,
                customerId
        );

        flushAndClear();

        assertEquals(HoldStatus.RELEASED, hold.getStatus());

        assertBalance("1000.00", "0.00");

        assertEquals(
                5,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldRejectInsufficientFunds() {

        topUp("100.00");

        assertThrows(
                IllegalStateException.class,
                () -> walletService.holdFunds(
                        walletId,
                        PAYMENT_ID,
                        new BigDecimal("200.00"),
                        customerId
                )
        );
    }

    @Test
    void shouldNotDuplicateTopUp() {

        topUp("1000.00");

        topUp("1000.00");

        assertBalance("1000.00", "0.00");

        assertEquals(
                1,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldNotDuplicatePaymentHold() {

        topUp("1000.00");

        holdFunds("300.00");

        holdFunds("300.00");

        assertBalance("700.00", "300.00");

        assertEquals(
                3,
                walletService.getTransactionHistory(walletId).size()
        );
    }
}
