package com.paylink.accounts.security;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

@Service
public class CurrentAccountService {

    private final UserAccountRepository userRepository;

    public CurrentAccountService(
            UserAccountRepository userRepository) {

        this.userRepository = userRepository;
    }

    public UserAccount getCurrentAccount(
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication is required");
        }

        UserAccount account = userRepository
                .findByPhone(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Account not found"));

        if (account.isBlocked()) {

            throw new AccessDeniedException(
                    "Account is blocked");
        }

        return account;
    }
}
