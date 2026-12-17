package com.paylink.payments.infrastructure;

import com.paylink.accounts.application.InsufficientFundsException;
import com.paylink.accounts.application.PaymentSettlementService;
import com.paylink.accounts.application.PlatformWalletService;
import com.paylink.accounts.application.WalletService;
import com.paylink.payments.application.port.WalletOperations;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Adapter: connects the WalletOperations port to Member 1's wallet module.
 */
@Component
public class AccountsWalletOperations implements WalletOperations {

    private final WalletService walletService;
    private final PaymentSettlementService settlementService;
    private final PlatformWalletService platformWalletService;

    public AccountsWalletOperations(
            WalletService walletService,
            PaymentSettlementService settlementService,
            PlatformWalletService platformWalletService) {

        this.walletService = walletService;
        this.settlementService = settlementService;
        this.platformWalletService = platformWalletService;
    }

    @Override
    public boolean holdFunds(Long walletId, Long paymentId, BigDecimal amount, Long actorId) {

        try {
            walletService.holdFunds(walletId, paymentId, amount, actorId);
            return true;
        } catch (InsufficientFundsException e) {
            return false;
        }
    }

    @Override
    public void releaseFunds(Long walletId, Long paymentId, Long actorId) {
        walletService.releaseFunds(walletId, paymentId, actorId);
    }

    @Override
    public void settle(
            Long paymentId,
            Long customerWalletId,
            Long agentWalletId,
            BigDecimal billAmount,
            BigDecimal fee,
            BigDecimal commissionRate,
            Long actorId) {

        settlementService.settleSuccessfulPayment(
                paymentId,
                customerWalletId,
                agentWalletId,
                platformWalletService.getPlatformWalletId(),
                billAmount,
                fee,
                commissionRate,
                actorId);
    }
}
