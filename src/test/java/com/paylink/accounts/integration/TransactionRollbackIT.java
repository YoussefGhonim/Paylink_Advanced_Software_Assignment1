package com.paylink.accounts.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

@SpringBootTest
@ActiveProfiles("integration")
class TransactionRollbackIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoSpyBean
    private AuditService auditService;

    private Long customerId;
    private Long walletId;

    @BeforeEach
    void setUp() {

        UserAccount customer = accountService.registerCustomer(
                "Rollback Test Customer",
                "01099999994",
                "30301011234570",
                "TestPass123"
        );

        customerId = customer.getId();

        walletId = walletRepository
                .findByUserId(customerId)
                .orElseThrow()
                .getId();
    }

    @AfterEach
    void cleanUp() {

        reset(auditService);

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
    void shouldRollbackTopUpWhenAuditFails() {

        doThrow(new IllegalStateException("Audit failure"))
                .when(auditService)
                .recordAction(
                        eq(customerId),
                        eq("WALLET_TOP_UP"),
                        eq("WALLET"),
                        eq(walletId),
                        anyString(),
                        isNull(),
                        anyString()
                );

        assertThrows(
                IllegalStateException.class,
                () -> walletService.topUp(
                        walletId,
                        new BigDecimal("500.00"),
                        customerId,
                        "Rollback test",
                        "ROLLBACK-TOPUP-001"
                )
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(
                        walletService.getBalance(walletId)
                                .availableBalance()
                )
        );

        assertEquals(
                0,
                walletService.getTransactionHistory(walletId).size()
        );
    }

    @Test
    void shouldRollbackHoldWhenAuditFails() {

        walletService.topUp(
                walletId,
                new BigDecimal("1000.00"),
                customerId,
                "Initial funding",
                "ROLLBACK-TOPUP-002"
        );

        doThrow(new IllegalStateException("Audit failure"))
                .when(auditService)
                .recordAction(
                        eq(customerId),
                        eq("HOLD_FUNDS"),
                        eq("WALLET"),
                        eq(walletId),
                        anyString(),
                        isNull(),
                        anyString()
                );

        assertThrows(
                IllegalStateException.class,
                () -> walletService.holdFunds(
                        walletId,
                        900002L,
                        new BigDecimal("300.00"),
                        customerId
                )
        );

        var balance = walletService.getBalance(walletId);

        assertEquals(
                0,
                new BigDecimal("1000.00")
                        .compareTo(balance.availableBalance())
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(balance.heldBalance())
        );

        assertEquals(
                1,
                walletService.getTransactionHistory(walletId).size()
        );

        Integer holdCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM wallet_holds WHERE wallet_id = ?",
                Integer.class,
                walletId
        );

        assertEquals(1 - 1, holdCount);
    }
}
