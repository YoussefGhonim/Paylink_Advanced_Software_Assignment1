package com.paylink.accounts.infrastructure;

import com.paylink.accounts.domain.WalletHold;
import com.paylink.accounts.domain.HoldStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WalletHoldRepository
        extends JpaRepository<WalletHold, Long> {

    Optional<WalletHold> findByPaymentId(Long paymentId);

    boolean existsByPaymentId(Long paymentId);

    List<WalletHold> findByWalletIdAndStatus(
            Long walletId,
            HoldStatus status);
}
