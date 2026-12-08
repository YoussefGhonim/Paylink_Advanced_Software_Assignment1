package com.paylink.accounts.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("integration")
class WalletConcurrencyIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long customerId;
    private Long walletId;

    @BeforeEach
    void setUp() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals("paylink_test", databaseName);

        UserAccount customer = accountService.registerCustomer(
                "Concurrency Test Customer",
                "01099999995",
                "30301011234571",
                "TestPass123"
        );

        customerId = customer.getId();

        walletId = walletRepository
                .findByUserId(customerId)
                .orElseThrow()
                .getId();

        walletService.topUp(
                walletId,
                new BigDecimal("1000.00"),
                customerId,
                "Concurrency test funding",
                "CONCURRENCY-TOPUP-001"
        );
    }

    @AfterEach
    void cleanUp() {

        if (walletId != null) {

            jdbcTemplate.update(
                    "DELETE FROM ledger_entries WHERE wallet_id = ?",
                    walletId
            );

            jdbcTemplate.update(
                    "DELETE FROM wallet_holds WHERE wallet_id = ?",
                    walletId
            );

            jdbcTemplate.update(
                    "DELETE FROM wallets WHERE id = ?",
                    walletId
            );
        }

        if (customerId != null) {

            jdbcTemplate.update(
                    "DELETE FROM audit_logs WHERE actor_id = ?",
                    customerId
            );

            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?",
                    customerId
            );
        }
    }

    @Test
    void shouldPreventConcurrentOverspending() throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {

            Future<Boolean> paymentOne = executor.submit(
                    () -> attemptPayment(910001L, ready, start)
            );

            Future<Boolean> paymentTwo = executor.submit(
                    () -> attemptPayment(910002L, ready, start)
            );

            assertTrue(ready.await(10, TimeUnit.SECONDS));

            start.countDown();

            boolean firstSucceeded =
                    paymentOne.get(30, TimeUnit.SECONDS);

            boolean secondSucceeded =
                    paymentTwo.get(30, TimeUnit.SECONDS);

            int successfulPayments =
                    (firstSucceeded ? 1 : 0)
                    + (secondSucceeded ? 1 : 0);

            assertEquals(1, successfulPayments);

            var balance = walletService.getBalance(walletId);

            assertEquals(
                    0,
                    new BigDecimal("300.00")
                            .compareTo(balance.availableBalance())
            );

            assertEquals(
                    0,
                    new BigDecimal("700.00")
                            .compareTo(balance.heldBalance())
            );

            Integer holdCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM wallet_holds WHERE wallet_id = ?",
                    Integer.class,
                    walletId
            );

            assertEquals(1, holdCount);

            assertEquals(
                    3,
                    walletService.getTransactionHistory(walletId).size()
            );

        } finally {

            start.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(30, TimeUnit.SECONDS)
            );
        }
    }

    private boolean attemptPayment(
            Long paymentId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        ready.countDown();

        if (!start.await(10, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Start timeout");
        }

        try {

            walletService.holdFunds(
                    walletId,
                    paymentId,
                    new BigDecimal("700.00"),
                    customerId
            );

            return true;

        } catch (IllegalStateException exception) {

            if ("Insufficient available balance"
                    .equals(exception.getMessage())) {

                return false;
            }

            throw exception;
        }
    }
}
