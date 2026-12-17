package com.paylink.billers.infrastructure;

import com.paylink.billers.domain.BillerCallback;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BillerCallbackRepository extends JpaRepository<BillerCallback, Long> {

    /** True when the payment already had its deciding (first) callback. */
    boolean existsByPaymentIdAndDuplicateFalse(Long paymentId);

    List<BillerCallback> findByPaymentIdOrderByIdAsc(Long paymentId);
}
