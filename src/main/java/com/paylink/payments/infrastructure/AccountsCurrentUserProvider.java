package com.paylink.payments.infrastructure;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.security.CurrentAccountService;
import com.paylink.payments.api.CurrentUser;
import com.paylink.payments.api.CurrentUserProvider;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Adapter: the logged-in user from Member 1's CurrentAccountService.
 */
@Component
public class AccountsCurrentUserProvider implements CurrentUserProvider {

    private final CurrentAccountService currentAccountService;

    public AccountsCurrentUserProvider(CurrentAccountService currentAccountService) {
        this.currentAccountService = currentAccountService;
    }

    @Override
    public CurrentUser current(Authentication authentication) {

        UserAccount account = currentAccountService.getCurrentAccount(authentication);

        return new CurrentUser(account.getId(), account.getRole().name());
    }
}
