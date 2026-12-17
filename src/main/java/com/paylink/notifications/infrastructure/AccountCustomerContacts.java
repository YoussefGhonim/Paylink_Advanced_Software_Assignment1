package com.paylink.notifications.infrastructure;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.notifications.application.CustomerContacts;

import org.springframework.stereotype.Component;

import java.util.Optional;

/** Reads the phone number from Member 1's users table (read only). */
@Component
public class AccountCustomerContacts implements CustomerContacts {

    private final UserAccountRepository users;

    public AccountCustomerContacts(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    public Optional<String> phoneOf(Long userId) {
        return users.findById(userId).map(UserAccount::getPhone);
    }
}
