package com.paylink.reconciliation.application;

import com.paylink.reconciliation.domain.PaymentRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Port: read-only access to the payments and billers that reconciliation compares with. */
public interface SettlementPayments {

    Optional<Long> billerIdOf(String billerCode);

    Optional<PaymentRecord> findByReference(String reference);

    /** Payments of this biller on this day that were sent to the biller (so it should know them). */
    List<PaymentRecord> sentToBiller(Long billerId, LocalDate day);
}
