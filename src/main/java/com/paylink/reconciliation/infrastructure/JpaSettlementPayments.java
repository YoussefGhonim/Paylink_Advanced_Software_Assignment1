package com.paylink.reconciliation.infrastructure;

import com.paylink.payments.domain.Payment;
import com.paylink.reconciliation.application.SettlementPayments;
import com.paylink.reconciliation.domain.PaymentRecord;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Reads payments and billers from the database for reconciliation. */
@Component
public class JpaSettlementPayments implements SettlementPayments {

    private final ReconciliationPaymentQueries queries;

    public JpaSettlementPayments(ReconciliationPaymentQueries queries) {
        this.queries = queries;
    }

    @Override
    public Optional<Long> billerIdOf(String billerCode) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public Optional<PaymentRecord> findByReference(String reference) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public List<PaymentRecord> sentToBiller(Long billerId, LocalDate day) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
