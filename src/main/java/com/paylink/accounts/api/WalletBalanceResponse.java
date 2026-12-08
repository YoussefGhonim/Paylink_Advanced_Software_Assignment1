package com.paylink.accounts.api;

import com.paylink.accounts.application.WalletBalance;

import java.math.BigDecimal;

public record WalletBalanceResponse(
        Long walletId,
        String currency,
        BigDecimal availableBalance,
        BigDecimal heldBalance,
        BigDecimal totalBalance) {

    public static WalletBalanceResponse from(
            WalletBalance balance) {

        return new WalletBalanceResponse(
                balance.walletId(),
                balance.currency(),
                balance.availableBalance(),
                balance.heldBalance(),
                balance.totalBalance()
        );
    }
}
