package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import java.util.Optional;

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
    @Test
void shouldVerifyBasicCustomer() {

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    when(userRepository.findById(1L))
            .thenReturn(Optional.of(customer));

    UserAccount result =
            accountService.verifyCustomer(1L, 2L);

    assertEquals(
            VerificationLevel.VERIFIED,
            result.getVerificationLevel());

    verify(userRepository).save(customer);

    verify(auditService).recordAction(
            eq(2L),
            eq("VERIFY_CUSTOMER"),
            eq("USER"),
            eq(1L),
            anyString(),
            anyString(),
            anyString()
    );
}

@Test
void shouldRejectVerificationOfMissingCustomer() {

    when(userRepository.findById(99L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.verifyCustomer(99L, 2L)
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldNotVerifyCustomerTwice() {

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    customer.verify();

    when(userRepository.findById(1L))
            .thenReturn(Optional.of(customer));

    UserAccount result =
            accountService.verifyCustomer(1L, 2L);

    assertEquals(
            VerificationLevel.VERIFIED,
            result.getVerificationLevel());

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}

@Test
void shouldRejectVerificationOfBlockedCustomer() {

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    customer.block();

    when(userRepository.findById(1L))
            .thenReturn(Optional.of(customer));

    assertThrows(
            IllegalStateException.class,
            () -> accountService.verifyCustomer(1L, 2L)
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}
}