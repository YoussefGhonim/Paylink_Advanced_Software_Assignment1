package com.paylink.accounts.application;

import com.paylink.accounts.domain.*;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;
import jakarta.persistence.EntityManager;
import org.springframework.test.util.ReflectionTestUtils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.time.LocalDateTime;

class AccountServiceTest {

    private UserAccountRepository userRepository;
    private WalletRepository walletRepository;
    private AuditService auditService;
    private AccountService accountService;
    private EntityManager entityManager;

    @BeforeEach
void setUp() {

    userRepository = mock(UserAccountRepository.class);
    walletRepository = mock(WalletRepository.class);
    auditService = mock(AuditService.class);

    accountService = new AccountService(
            userRepository,
            walletRepository,
            auditService);

    entityManager = mock(EntityManager.class);

    ReflectionTestUtils.setField(
            accountService,
            "entityManager",
            entityManager);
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
mockValidAdmin();
    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    mockLockedCustomer(customer);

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

        mockValidAdmin();
    when(walletRepository.findByUserId(99L))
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
        mockValidAdmin();

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    customer.verify();

    mockLockedCustomer(customer);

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

        mockValidAdmin();
    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    customer.block();

    mockLockedCustomer(customer);

    assertThrows(
            IllegalStateException.class,
            () -> accountService.verifyCustomer(1L, 2L)
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}
@Test
void shouldBlockCustomerSuccessfully() {

    UserAccount support = mock(UserAccount.class);

    when(support.getRole()).thenReturn(Role.SUPPORT);

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    Wallet wallet = mock(Wallet.class);

    when(wallet.getId()).thenReturn(10L);
    when(wallet.getUser()).thenReturn(customer);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(support));

    when(walletRepository.findByUserId(1L))
            .thenReturn(Optional.of(wallet));

    when(walletRepository.findByIdForUpdate(10L))
            .thenReturn(Optional.of(wallet));

    UserAccount result = accountService.blockCustomer(
            1L, 2L, "Suspicious activity");

    assertEquals(
            AccountStatus.BLOCKED,
            result.getStatus());

    assertTrue(result.isBlocked());

    verify(userRepository).save(customer);

    verify(auditService).recordAction(
            eq(2L),
            eq("BLOCK_CUSTOMER"),
            eq("USER"),
            eq(1L),
            eq("Suspicious activity"),
            anyString(),
            anyString()
    );
}
@Test
void shouldUnblockCustomerSuccessfully() {

    UserAccount support = mock(UserAccount.class);

    when(support.getRole()).thenReturn(Role.SUPPORT);

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    customer.block();

    Wallet wallet = mock(Wallet.class);

    when(wallet.getId()).thenReturn(10L);
    when(wallet.getUser()).thenReturn(customer);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(support));

    when(walletRepository.findByUserId(1L))
            .thenReturn(Optional.of(wallet));

    when(walletRepository.findByIdForUpdate(10L))
            .thenReturn(Optional.of(wallet));

    UserAccount result = accountService.unblockCustomer(
            1L, 2L, "Investigation completed");

    assertEquals(
            AccountStatus.ACTIVE,
            result.getStatus());

    assertFalse(result.isBlocked());

    verify(userRepository).save(customer);

    verify(auditService).recordAction(
            eq(2L),
            eq("UNBLOCK_CUSTOMER"),
            eq("USER"),
            eq(1L),
            eq("Investigation completed"),
            anyString(),
            anyString()
    );
}
@Test
void shouldRejectUnauthorizedBlocking() {

    UserAccount actor = mock(UserAccount.class);

    when(actor.getRole()).thenReturn(Role.CUSTOMER);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(actor));

    assertThrows(
            IllegalStateException.class,
            () -> accountService.blockCustomer(
                    1L, 2L, "Suspicious activity")
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectBlockingWithoutReason() {

    UserAccount support = mock(UserAccount.class);

    when(support.getRole()).thenReturn(Role.SUPPORT);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(support));

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.blockCustomer(
                    1L, 2L, "")
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(auditService);
}
@Test
void shouldRejectBlockingMissingCustomer() {

    UserAccount support = mock(UserAccount.class);

    when(support.getRole()).thenReturn(Role.SUPPORT);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(support));

    when(walletRepository.findByUserId(99L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.blockCustomer(
                    99L, 2L, "Suspicious activity")
    );

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}
private void mockValidAdmin() {

    UserAccount admin = mock(UserAccount.class);

    when(admin.getRole()).thenReturn(Role.ADMIN);

    when(admin.isBlocked()).thenReturn(false);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(admin));
}
private void mockLockedCustomer(UserAccount customer) {

    Wallet wallet = mock(Wallet.class);

    when(wallet.getId()).thenReturn(10L);
    when(wallet.getUser()).thenReturn(customer);

    when(walletRepository.findByUserId(1L))
            .thenReturn(Optional.of(wallet));

    when(walletRepository.findByIdForUpdate(10L))
            .thenReturn(Optional.of(wallet));
}

@Test
void shouldRejectVerificationByNonAdmin() {

    UserAccount employee = mock(UserAccount.class);

    when(employee.getRole()).thenReturn(Role.SUPPORT);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(employee));

    assertThrows(
            AccessDeniedException.class,
            () -> accountService.verifyCustomer(1L, 2L)
    );

    verify(userRepository, never()).save(any());

    verifyNoInteractions(auditService);
}

@Test
void shouldRejectVerificationByBlockedAdmin() {

    UserAccount admin = mock(UserAccount.class);

    when(admin.getRole()).thenReturn(Role.ADMIN);

    when(admin.isBlocked()).thenReturn(true);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(admin));

    assertThrows(
            AccessDeniedException.class,
            () -> accountService.verifyCustomer(1L, 2L)
    );

    verify(userRepository, never()).save(any());

    verifyNoInteractions(auditService);
}

@Test
void shouldRejectVerificationByMissingAdmin() {

    when(userRepository.findById(99L))
            .thenReturn(Optional.empty());

    assertThrows(
            AccessDeniedException.class,
            () -> accountService.verifyCustomer(1L, 99L)
    );

    verify(userRepository, never()).save(any());

    verifyNoInteractions(auditService);
}

@Test
void shouldRejectVerificationWithoutAdminId() {

    assertThrows(
            AccessDeniedException.class,
            () -> accountService.verifyCustomer(1L, null)
    );

    verify(userRepository, never()).save(any());

    verifyNoInteractions(auditService);
}

@Test
void shouldRejectVerificationOfNonCustomer() {

    mockValidAdmin();

    UserAccount employee = mock(UserAccount.class);

    when(employee.getRole()).thenReturn(Role.AGENT);

    mockLockedCustomer(employee);

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.verifyCustomer(1L, 2L)
    );

    verify(userRepository, never()).save(any());

    verifyNoInteractions(auditService);
}

private UserAccount prepareSuspensionCustomer() {

    UserAccount customer = new UserAccount(
            "Test Customer",
            "01012345678",
            "30301011234567",
            "hashedPassword"
    );

    mockLockedCustomer(customer);

    return customer;
}

@Test
void shouldSuspendCustomerSuccessfully() {

    UserAccount customer = prepareSuspensionCustomer();

    LocalDateTime until =
            LocalDateTime.now().plusMinutes(10);

    UserAccount result = accountService.suspendCustomer(
            1L, until, "Payment velocity violation");

    assertTrue(result.isSuspended());
    assertFalse(result.isBlocked());
    assertFalse(result.canMakePayments());

    assertEquals(
            AccountStatus.ACTIVE,
            result.getStatus());

    assertEquals(
            until,
            result.getSuspendedUntil());

    verify(userRepository).save(customer);

    verify(auditService).recordAction(
            isNull(),
            eq("SUSPEND_CUSTOMER"),
            eq("USER"),
            eq(1L),
            eq("Payment velocity violation"),
            anyString(),
            anyString()
    );
}

@Test
void shouldRejectExpiredSuspension() {

    LocalDateTime until =
            LocalDateTime.now().minusMinutes(1);

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.suspendCustomer(
                    1L, until, "Velocity violation"));

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(auditService);

    verify(userRepository, never())
            .save(any(UserAccount.class));
}

@Test
void shouldRejectMissingSuspensionExpiration() {

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.suspendCustomer(
                    1L, null, "Velocity violation"));

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(auditService);
}

@Test
void shouldRejectSuspensionWithoutReason() {

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.suspendCustomer(
                    1L,
                    LocalDateTime.now().plusMinutes(10),
                    ""));

    verifyNoInteractions(walletRepository);
    verifyNoInteractions(auditService);
}

@Test
void shouldNotShortenExistingSuspension() {

    UserAccount customer = prepareSuspensionCustomer();

    LocalDateTime originalUntil =
            LocalDateTime.now().plusMinutes(10);

    customer.suspendUntil(originalUntil);

    accountService.suspendCustomer(
            1L,
            originalUntil.minusMinutes(5),
            "Velocity violation");

    assertEquals(
            originalUntil,
            customer.getSuspendedUntil());

    verify(userRepository, never())
            .save(any(UserAccount.class));

    verifyNoInteractions(auditService);
}

@Test
void shouldExtendExistingSuspension() {

    UserAccount customer = prepareSuspensionCustomer();

    LocalDateTime originalUntil =
            LocalDateTime.now().plusMinutes(10);

    customer.suspendUntil(originalUntil);

    LocalDateTime newUntil =
            originalUntil.plusMinutes(5);

    accountService.suspendCustomer(
            1L, newUntil, "Repeated violation");

    assertEquals(
            newUntil,
            customer.getSuspendedUntil());

    verify(userRepository).save(customer);

    verify(auditService).recordAction(
            isNull(),
            eq("SUSPEND_CUSTOMER"),
            eq("USER"),
            eq(1L),
            eq("Repeated violation"),
            anyString(),
            anyString()
    );
}

@Test
void shouldPreservePermanentBlockDuringSuspension() {

    UserAccount customer = prepareSuspensionCustomer();

    customer.block();

    accountService.suspendCustomer(
            1L,
            LocalDateTime.now().plusMinutes(10),
            "Velocity violation");

    assertTrue(customer.isBlocked());
    assertTrue(customer.isSuspended());
    assertFalse(customer.canMakePayments());

    assertEquals(
            AccountStatus.BLOCKED,
            customer.getStatus());
}

@Test
void shouldPreserveSuspensionAfterUnblocking() {

    UserAccount customer = prepareSuspensionCustomer();

    UserAccount support = mock(UserAccount.class);

    when(support.getRole()).thenReturn(Role.SUPPORT);

    when(userRepository.findById(2L))
            .thenReturn(Optional.of(support));

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    customer.block();

    accountService.unblockCustomer(
            1L, 2L, "Investigation completed");

    assertFalse(customer.isBlocked());
    assertTrue(customer.isSuspended());
    assertFalse(customer.canMakePayments());
}

@Test
void shouldRejectSuspensionOfMissingCustomer() {

    when(walletRepository.findByUserId(99L))
            .thenReturn(Optional.empty());

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.suspendCustomer(
                    99L,
                    LocalDateTime.now().plusMinutes(10),
                    "Velocity violation"));

    verifyNoInteractions(auditService);

    verify(userRepository, never())
            .save(any(UserAccount.class));
}

@Test
void shouldRejectSuspensionOfNonCustomer() {

    UserAccount employee = mock(UserAccount.class);
    Wallet wallet = mock(Wallet.class);

    when(employee.getRole()).thenReturn(Role.AGENT);
    when(wallet.getId()).thenReturn(10L);
    when(wallet.getUser()).thenReturn(employee);

    when(walletRepository.findByUserId(1L))
            .thenReturn(Optional.of(wallet));

    when(walletRepository.findByIdForUpdate(10L))
            .thenReturn(Optional.of(wallet));

    assertThrows(
            IllegalArgumentException.class,
            () -> accountService.suspendCustomer(
                    1L,
                    LocalDateTime.now().plusMinutes(10),
                    "Velocity violation"));

    verifyNoInteractions(auditService);
}

    @Test
    void shouldLockWalletBeforeVerifyingCustomer() {

        mockValidAdmin();

        UserAccount customer = prepareSuspensionCustomer();

        accountService.verifyCustomer(1L, 2L);

        var order = inOrder(
                walletRepository,
                entityManager,
                userRepository);

        order.verify(walletRepository)
                .findByIdForUpdate(10L);

        order.verify(entityManager)
                .refresh(customer);

        order.verify(userRepository)
                .save(customer);

        assertEquals(
                VerificationLevel.VERIFIED,
                customer.getVerificationLevel());
    }

    @Test
    void shouldRejectVerificationWhenRefreshRevealsBlock() {

        mockValidAdmin();

        UserAccount customer = prepareSuspensionCustomer();

        doAnswer(invocation -> {

            customer.block();

            return null;

        }).when(entityManager).refresh(customer);

        assertThrows(
                IllegalStateException.class,
                () -> accountService.verifyCustomer(1L, 2L)
        );

        assertTrue(customer.isBlocked());

        assertEquals(
                VerificationLevel.BASIC,
                customer.getVerificationLevel());

        verify(userRepository, never())
                .save(any(UserAccount.class));

        verifyNoInteractions(auditService);
    }
}
