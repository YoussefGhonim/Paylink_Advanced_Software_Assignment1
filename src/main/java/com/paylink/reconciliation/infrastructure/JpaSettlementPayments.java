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
        return queries.findBillerIdByCode(billerCode.toUpperCase(Locale.ROOT));
    }

    @Override
    public Optional<PaymentRecord> findByReference(String reference) {
        return queries.findByReference(reference).map(JpaSettlementPayments::toRecord);
    }

    @Override
    public List<PaymentRecord> sentToBiller(Long billerId, LocalDate day) {
        return queries.findSentToBiller(billerId, day.atStartOfDay(), day.plusDays(1).atStartOfDay()).stream()
                .map(JpaSettlementPayments::toRecord).toList();
    }

    static PaymentRecord toRecord(Payment payment) {
        return new PaymentRecord(payment.getId(), payment.getReference(), payment.getStatus(),
                payment.getBillAmount());
    }
}
