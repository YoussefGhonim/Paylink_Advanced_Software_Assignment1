package com.paylink.accounts.domain;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserAccountTest {

    private final UserAccount customer =
            new UserAccount(
                    "Test Customer",
                    "01012345678",
                    "30301011234567",
                    "hashedPassword"
            );

    @Test
    void shouldAllowActiveCustomerToMakePayments() {

        assertFalse(customer.isBlocked());
        assertFalse(customer.isSuspended());
        assertTrue(customer.canMakePayments());
    }

    @Test
    void shouldAutomaticallyExpireSuspension() {

        ReflectionTestUtils.setField(
                customer,
                "suspendedUntil",
                LocalDateTime.now().minusMinutes(1));

        assertFalse(customer.isSuspended());
        assertTrue(customer.canMakePayments());
    }

    @Test
    void shouldRemainBlockedAfterSuspensionExpires() {

        customer.block();

        ReflectionTestUtils.setField(
                customer,
                "suspendedUntil",
                LocalDateTime.now().minusMinutes(1));

        assertFalse(customer.isSuspended());
        assertTrue(customer.isBlocked());
        assertFalse(customer.canMakePayments());
    }

    @Test
    void shouldRejectPaymentsDuringSuspension() {

        customer.suspendUntil(
                LocalDateTime.now().plusMinutes(10));

        assertTrue(customer.isSuspended());
        assertFalse(customer.isBlocked());
        assertFalse(customer.canMakePayments());
    }
}
