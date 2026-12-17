package com.paylink.notifications.infrastructure;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccountCustomerContactsTest {

    @Test
    void returnsThePhoneOfAnExistingUser() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        UserAccount user = mock(UserAccount.class);
        when(user.getPhone()).thenReturn("01011112222");
        when(users.findById(5L)).thenReturn(Optional.of(user));

        assertEquals(Optional.of("01011112222"), new AccountCustomerContacts(users).phoneOf(5L));
    }

    @Test
    void returnsEmptyForAnUnknownUser() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertTrue(new AccountCustomerContacts(users).phoneOf(9L).isEmpty());
    }
}
