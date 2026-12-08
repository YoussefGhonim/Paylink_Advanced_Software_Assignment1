package com.paylink.accounts.security;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountUserDetailsServiceTest {

    private UserAccountRepository userRepository;
    private AccountUserDetailsService userDetailsService;
    private UserAccount customer;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserAccountRepository.class);

        userDetailsService =
                new AccountUserDetailsService(userRepository);

        customer = new UserAccount(
                "Test Customer",
                "01012345678",
                "30301011234567",
                new BCryptPasswordEncoder()
                        .encode("TestPass123")
        );
    }

    @Test
    void shouldLoadCustomerSuccessfully() {

        when(userRepository.findByPhone("01012345678"))
                .thenReturn(Optional.of(customer));

        UserDetails details =
                userDetailsService.loadUserByUsername(
                        "01012345678");

        assertEquals(
                "01012345678",
                details.getUsername());

        assertEquals(
                customer.getPasswordHash(),
                details.getPassword());

        assertTrue(details.isAccountNonLocked());
        assertTrue(details.isEnabled());

        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_CUSTOMER")));
    }

    @Test
    void shouldRejectUnknownPhone() {

        when(userRepository.findByPhone("01000000000"))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername(
                        "01000000000")
        );
    }

    @Test
    void shouldIdentifyBlockedCustomer() {

        customer.block();

        when(userRepository.findByPhone("01012345678"))
                .thenReturn(Optional.of(customer));

        UserDetails details =
                userDetailsService.loadUserByUsername(
                        "01012345678");

        assertFalse(details.isAccountNonLocked());
    }

    @Test
void shouldAllowSuspendedCustomerToLogin() {

    customer.suspendUntil(
            LocalDateTime.now().plusMinutes(10));

    when(userRepository.findByPhone("01012345678"))
            .thenReturn(Optional.of(customer));

    UserDetails details =
            userDetailsService.loadUserByUsername(
                    "01012345678");

    assertTrue(details.isAccountNonLocked());
}

    @Test
void shouldAllowExpiredSuspension() {

    ReflectionTestUtils.setField(
            customer,
            "suspendedUntil",
            LocalDateTime.now().minusMinutes(1));

    when(userRepository.findByPhone("01012345678"))
            .thenReturn(Optional.of(customer));

    UserDetails details =
            userDetailsService.loadUserByUsername(
                    "01012345678");

    assertTrue(details.isAccountNonLocked());
}

    @Test
    void shouldAssignAdminRole() {

        UserAccount admin = mock(UserAccount.class);

        when(admin.getPhone())
                .thenReturn("01011111111");

        when(admin.getPasswordHash())
                .thenReturn("hashedPassword");

        when(admin.getRole())
                .thenReturn(Role.ADMIN);

        when(admin.isBlocked())
                .thenReturn(false);

        when(userRepository.findByPhone("01011111111"))
                .thenReturn(Optional.of(admin));

        UserDetails details =
                userDetailsService.loadUserByUsername(
                        "01011111111");

        assertTrue(details.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority()
                                .equals("ROLE_ADMIN")));
    }

    @Test
    void shouldMatchCorrectPassword() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        assertTrue(encoder.matches(
                "TestPass123",
                customer.getPasswordHash()));
    }

    @Test
    void shouldRejectIncorrectPassword() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        assertFalse(encoder.matches(
                "WrongPassword",
                customer.getPasswordHash()));
    }
}
