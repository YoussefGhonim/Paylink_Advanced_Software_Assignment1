package com.paylink.accounts.api;

import com.paylink.accounts.application.WalletService;
import com.paylink.accounts.domain.UserAccount;
import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.domain.Role;
import com.paylink.accounts.infrastructure.WalletRepository;
import com.paylink.accounts.security.CurrentAccountService;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final WalletRepository walletRepository;
    private final CurrentAccountService currentAccountService;

    public WalletController(
            WalletService walletService,
            WalletRepository walletRepository,
            CurrentAccountService currentAccountService) {

        this.walletService = walletService;
        this.walletRepository = walletRepository;
        this.currentAccountService = currentAccountService;
    }

    @GetMapping("/balance")
    public WalletBalanceResponse getBalance(
            Authentication authentication) {

        Wallet wallet = getCustomerWallet(authentication);

        return WalletBalanceResponse.from(
                walletService.getBalance(wallet.getId())
        );
    }

    @GetMapping("/history")
    public List<LedgerEntryResponse> getHistory(
            Authentication authentication) {

        Wallet wallet = getCustomerWallet(authentication);

        return walletService
                .getTransactionHistory(wallet.getId())
                .stream()
                .map(LedgerEntryResponse::from)
                .toList();
    }

    private Wallet getCustomerWallet(
            Authentication authentication) {

        UserAccount customer =
                currentAccountService.getCurrentAccount(
                        authentication);

        if (customer.getRole() != Role.CUSTOMER) {

            throw new AccessDeniedException(
                    "Only customers can access this endpoint");
        }

        return walletRepository
                .findByUserId(customer.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Customer wallet not found"));
    }
}
