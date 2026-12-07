package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {

    private UserAccountRepository userRepository;
    private WalletRepository walletRepository;
    private AuditService auditService;
    private AccountService accountService;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserAccountRepository.class);
        walletRepository = mock(WalletRepository.class);
        auditService = mock(AuditService.class);

        accountService = new AccountService(
                userRepository,
                walletRepository,
                auditService);
    }

    @Test
    void shouldRegisterBasicCustomer() {

        when(userRepository.save(any(UserAccount.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserAccount customer = accountService.registerCustomer(
                "Test Customer",
                "01012345678",
                "30301011234567",
                "Password123"
        );

        assertEquals(Role.CUSTOMER, customer.getRole());

        assertEquals(
                VerificationLevel.BASIC,
                customer.getVerificationLevel());

        assertEquals(
                AccountStatus.ACTIVE,
                customer.getStatus());

        assertTrue(new BCryptPasswordEncoder().matches(
                "Password123",
                customer.getPasswordHash()));

        verify(userRepository).save(any(UserAccount.class));
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void shouldRejectDuplicatePhone() {

        when(userRepository.existsByPhone("01012345678"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.registerCustomer(
                        "Test Customer",
                        "01012345678",
                        "30301011234567",
                        "Password123"
                )
        );

        verify(userRepository, never())
                .save(any(UserAccount.class));

        verifyNoInteractions(walletRepository);
    }

    @Test
    void shouldRejectDuplicateNationalId() {

        when(userRepository.existsByNationalId("30301011234567"))
                .thenReturn(true);

        assertThrows(
                IllegalArgumentException.class,
                () -> accountService.registerCustomer(
                        "Test Customer",
                        "01012345678",
                        "30301011234567",
                        "Password123"
                )
        );

        verify(userRepository, never())
                .save(any(UserAccount.class));

        verifyNoInteractions(walletRepository);
    }
}