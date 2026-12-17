package com.paylink.accounts.security;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.UserAccountRepository;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AccountUserDetailsService
        implements UserDetailsService {

    private final UserAccountRepository userRepository;

    public AccountUserDetailsService(
            UserAccountRepository userRepository) {

        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String phone)
            throws UsernameNotFoundException {

        UserAccount account = userRepository
                .findByPhone(phone)
                .orElseThrow(() ->
                        new UsernameNotFoundException(
                                "Invalid credentials"));

        return User.builder()
                .username(account.getPhone())
                .password(account.getPasswordHash())
                .roles(account.getRole().name())
                .accountLocked(account.isBlocked())
                .build();
    }
}
