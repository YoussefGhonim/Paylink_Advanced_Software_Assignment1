package com.paylink.accounts.application;

import com.paylink.accounts.domain.Wallet;
import com.paylink.accounts.infrastructure.WalletRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlatformWalletService {

    private final WalletRepository walletRepository;

    public PlatformWalletService(
            WalletRepository walletRepository) {

        this.walletRepository = walletRepository;
    }

    @Transactional(readOnly = true)
    public Long getPlatformWalletId() {

        Wallet wallet = walletRepository
                .findPlatformWallet()
                .orElseThrow(() -> new IllegalStateException(
                        "Platform wallet is not configured"));

        return wallet.getId();
    }
}
