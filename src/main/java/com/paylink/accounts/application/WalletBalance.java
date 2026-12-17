package com.paylink.accounts.application;

import java.math.BigDecimal;

public record WalletBalance(
        Long walletId,
        String currency,
        BigDecimal availableBalance,
        BigDecimal heldBalance) {

    public BigDecimal totalBalance() {
        return availableBalance.add(heldBalance);
    }
}
