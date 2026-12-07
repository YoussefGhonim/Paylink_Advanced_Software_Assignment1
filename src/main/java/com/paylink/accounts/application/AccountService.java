package com.paylink.accounts.application;

import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.audit.application.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Service
public class AccountService {

    private final UserAccountRepository userRepository;
    private final WalletRepository walletRepository;
    private final AuditService auditService;

    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public AccountService(
            UserAccountRepository userRepository,
            WalletRepository walletRepository,
            AuditService auditService) {

        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.auditService = auditService;
    }

    public UserAccount registerCustomer(
            String fullName,
            String phone,
            String nationalId,
            String password) {

        throw new UnsupportedOperationException(
                "Registration not implemented yet");
    }
}