package com.paylink.reconciliation.infrastructure;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;
import com.paylink.reconciliation.domain.PaymentRecord;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JpaSettlementPaymentsTest {

    private final ReconciliationPaymentQueries queries = mock(ReconciliationPaymentQueries.class);
    private final JpaSettlementPayments adapter = new JpaSettlementPayments(queries);

    private Payment payment() {
        return new Payment("PL-Q1", 5L, null, 9L, 1L, "key-q1", "hash-q1", "{}",
                new BigDecimal("350.00"), new BigDecimal("2.50"));
    }

    @Test
    void billerCodeIsLookedUpInCapitals() {
        when(queries.findBillerIdByCode("ELECTROCO")).thenReturn(Optional.of(1L));

        assertEquals(Optional.of(1L), adapter.billerIdOf("electroco"));
    }

    @Test
    void paymentIsTurnedIntoARecordWithTheBillAmount() {
        when(queries.findByReference("PL-Q1")).thenReturn(Optional.of(payment()));

        PaymentRecord record = adapter.findByReference("PL-Q1").orElseThrow();

        assertEquals("PL-Q1", record.reference());
        assertEquals(PaymentStatus.INITIATED, record.status());
        assertEquals(new BigDecimal("350.00"), record.billAmount());
    }

    @Test
    void paymentsOfTheDayAreSearchedFromMidnightToMidnight() {
        LocalDate day = LocalDate.of(2026, 12, 13);
        when(queries.findSentToBiller(1L, day.atStartOfDay(), day.plusDays(1).atStartOfDay()))
                .thenReturn(List.of(payment()));

        assertEquals(1, adapter.sentToBiller(1L, day).size());
    }
}
