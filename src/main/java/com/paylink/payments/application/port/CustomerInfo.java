package com.paylink.payments.application.port;

/**
 * What the payment module needs to know about a customer or an agent.
 */
public record CustomerInfo(
        Long userId,
        Long walletId,
        boolean canMakePayments,
        boolean verified) {
}
