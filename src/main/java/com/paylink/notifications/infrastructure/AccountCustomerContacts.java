package com.paylink.notifications.infrastructure;

import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.notifications.application.CustomerContacts;

import org.springframework.stereotype.Component;

import java.util.Optional;

/** Reads the phone number from Member 1's users table. TDD red: not written yet. */
@Component
public class AccountCustomerContacts implements CustomerContacts {

    public AccountCustomerContacts(UserAccountRepository users) {
        // field comes in the green step
    }

    @Override
    public Optional<String> phoneOf(Long userId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
