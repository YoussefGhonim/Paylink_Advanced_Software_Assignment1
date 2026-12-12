package com.paylink.payments.infrastructure;

import com.paylink.accounts.application.AccountService;
import com.paylink.accounts.domain.VerificationLevel;
import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.payments.application.port.CustomerDirectory;
import com.paylink.payments.application.port.CustomerInfo;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Adapter: connects the CustomerDirectory port to Member 1's accounts module.
 */
@Component
public class AccountsCustomerDirectory implements CustomerDirectory {

    private final UserAccountRepository userAccountRepository;
    private final WalletRepository walletRepository;
    private final AccountService accountService;

    public AccountsCustomerDirectory(
            UserAccountRepository userAccountRepository,
            WalletRepository walletRepository,
            AccountService accountService) {

        this.userAccountRepository = userAccountRepository;
        this.walletRepository = walletRepository;
        this.accountService = accountService;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CustomerInfo> find(Long userId) {

        return userAccountRepository.findById(userId)
                .flatMap(user -> walletRepository.findByUserId(user.getId())
                        .map(wallet -> new CustomerInfo(
                                user.getId(),
                                wallet.getId(),
                                user.canMakePayments(),
                                user.getVerificationLevel() == VerificationLevel.VERIFIED)));
    }

    @Override
    public void suspend(Long customerId, LocalDateTime until, String reason) {
        accountService.suspendCustomer(customerId, until, reason);
    }
}
