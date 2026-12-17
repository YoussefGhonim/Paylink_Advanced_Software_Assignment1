package com.paylink.payments.application.port;

import java.math.BigDecimal;

/**
 * Port: money movements in the wallet module (Member 1).
 */
public interface WalletOperations {

    /** Moves bill + fee from available to held. Returns false if the balance is too low. */
    boolean holdFunds(Long walletId, Long paymentId, BigDecimal amount, Long actorId);

    /** Gives held money back to the customer (failed payment). */
    void releaseFunds(Long walletId, Long paymentId, Long actorId);

    /** Captures the hold: bill to the biller, fee to the platform, commission to the agent. */
    void settle(
            Long paymentId,
            Long customerWalletId,
            Long agentWalletId,
            BigDecimal billAmount,
            BigDecimal fee,
            BigDecimal commissionRate,
            Long actorId);
}
