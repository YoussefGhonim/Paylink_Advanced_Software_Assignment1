package com.paylink.accounts.application;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;

import com.paylink.accounts.infrastructure.UserAccountRepository;
import com.paylink.accounts.infrastructure.WalletRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class FundingService {

    private final UserAccountRepository userRepository;
    private final WalletRepository walletRepository;
    private final WalletService walletService;

    public FundingService(
            UserAccountRepository userRepository,
            WalletRepository walletRepository,
            WalletService walletService) {

        this.userRepository = userRepository;
        this.walletRepository = walletRepository;
        this.walletService = walletService;
    }

    @Transactional
    public LedgerEntry cardTopUp(
            Long customerId,
            BigDecimal amount,
            boolean paymentApproved,
            String fundingReference) {

        if (!paymentApproved) {
            throw new IllegalStateException(
                    "Simulated card payment declined");
        }

        Wallet wallet = findCustomerWallet(customerId);

        return walletService.topUp(
                wallet.getId(),
                amount,
                customerId,
                "Simulated card top-up",
                fundingReference
        );
    }

    @Transactional
    public LedgerEntry agentCashTopUp(
            Long customerId,
            Long agentId,
            BigDecimal amount,
            String fundingReference) {

        validateAgent(agentId);

        Wallet wallet = findCustomerWallet(customerId);

        return walletService.topUp(
                wallet.getId(),
                amount,
                agentId,
                "Agent cash top-up",
                fundingReference
        );
    }

    private Wallet findCustomerWallet(Long customerId) {

        Wallet wallet = walletRepository
                .findByUserId(customerId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer wallet not found"));

        if (wallet.getUser().getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException(
                    "Account is not a customer account");
        }

        return wallet;
    }

    private void validateAgent(Long agentId) {

        UserAccount agent = userRepository
                .findById(agentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Agent not found"));

        if (agent.getRole() != Role.AGENT) {
            throw new IllegalStateException(
                    "Only agents can perform cash top-ups");
        }

        if (agent.isBlocked()) {
            throw new IllegalStateException(
                    "Blocked agents cannot perform cash top-ups");
        }
    }
}
