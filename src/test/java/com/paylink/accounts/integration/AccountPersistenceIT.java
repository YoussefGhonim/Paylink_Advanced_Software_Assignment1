package com.paylink.accounts.integration;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.application.DuplicateAccountException;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.AccountStatus;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.infrastructure.AuditLogRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
class AccountPersistenceIT {

    @Autowired
    private AccountService accountService;

    @Autowired
    private UserAccountRepository userRepository;

    @Autowired
    private WalletRepository walletRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private EntityManager entityManager;

    private static final String PHONE = "01099999991";
    private static final String NATIONAL_ID = "30301011234567";
    private static final String PASSWORD = "TestPass123";

    @BeforeEach
    void checkTestData() {
        assertFalse(userRepository.existsByPhone(PHONE));
        assertFalse(userRepository.existsByNationalId(NATIONAL_ID));
    }

    private UserAccount registerCustomer() {

        UserAccount customer = accountService.registerCustomer(
                "Integration Test Customer",
                PHONE,
                NATIONAL_ID,
                PASSWORD
        );

        entityManager.flush();
        entityManager.clear();

        return customer;
    }

    @Test
    void shouldPersistRegisteredCustomer() {

        UserAccount customer = registerCustomer();

        UserAccount savedCustomer = userRepository
                .findById(customer.getId())
                .orElseThrow();

        assertNotNull(savedCustomer.getId());
        assertEquals(PHONE, savedCustomer.getPhone());
        assertEquals(NATIONAL_ID, savedCustomer.getNationalId());
        assertEquals(Role.CUSTOMER, savedCustomer.getRole());
        assertEquals(AccountStatus.ACTIVE, savedCustomer.getStatus());
        assertEquals(
                VerificationLevel.BASIC,
                savedCustomer.getVerificationLevel()
        );
    }

    @Test
    void shouldCreateWalletForRegisteredCustomer() {

        UserAccount customer = registerCustomer();

        Wallet wallet = walletRepository
                .findByUserId(customer.getId())
                .orElseThrow();

        assertNotNull(wallet.getId());
        assertEquals(customer.getId(), wallet.getUser().getId());
        assertEquals("EGP", wallet.getCurrency());
    }

    @Test
    void shouldStoreHashedPassword() {

        UserAccount customer = registerCustomer();

        UserAccount savedCustomer = userRepository
                .findById(customer.getId())
                .orElseThrow();

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        assertFalse(
                PASSWORD.equals(savedCustomer.getPasswordHash())
        );

        assertTrue(
                encoder.matches(
                        PASSWORD,
                        savedCustomer.getPasswordHash()
                )
        );
    }

    @Test
    void shouldRejectDuplicatePhone() {

        registerCustomer();

        assertThrows(
                DuplicateAccountException.class,
                () -> accountService.registerCustomer(
                        "Another Customer",
                        PHONE,
                        "30301011234568",
                        PASSWORD
                )
        );
    }

    @Test
    void shouldRejectDuplicateNationalId() {

        registerCustomer();

        assertThrows(
                DuplicateAccountException.class,
                () -> accountService.registerCustomer(
                        "Another Customer",
                        "01099999992",
                        NATIONAL_ID,
                        PASSWORD
                )
        );
    }

    @Test
    void shouldPersistRegistrationAuditLog() {

        UserAccount customer = registerCustomer();

        var logs = auditLogRepository
                .findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
                        "USER",
                        customer.getId()
                );

        assertTrue(
                logs.stream().anyMatch(log ->
                        "REGISTER_CUSTOMER".equals(log.getAction())
                        && customer.getId().equals(log.getActorId())
                )
        );
    }
}
