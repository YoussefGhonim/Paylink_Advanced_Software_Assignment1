package com.paylink.payments.infrastructure;

import com.paylink.payments.domain.Payment;
import com.paylink.payments.domain.PaymentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /**
     * Statuses that count toward the daily limit: completed payments and
     * payments whose funds are still held (decision A-04).
     */
    Set<PaymentStatus> DAILY_LIMIT_STATUSES = EnumSet.of(
            PaymentStatus.FUNDS_HELD,
            PaymentStatus.SENT_TO_BILLER,
            PaymentStatus.UNKNOWN,
            PaymentStatus.COMPLETED);

    Optional<Payment> findByReference(String reference);

    /** Idempotency (FR-10): the same key from the same customer is the same payment. */
    Optional<Payment> findByCustomerIdAndIdempotencyKey(Long customerId, String idempotencyKey);

    /** Payment history (FR-20), newest first. */
    List<Payment> findByCustomerIdOrderByCreatedAtDescIdDesc(Long customerId);

    @Query("""
            SELECT COALESCE(SUM(p.billAmount), 0)
            FROM Payment p
            WHERE p.customerId = :customerId
            AND p.createdAt >= :since
            AND p.status IN :statuses
            """)
    BigDecimal sumBillAmountSince(
            @Param("customerId") Long customerId,
            @Param("since") LocalDateTime since,
            @Param("statuses") Set<PaymentStatus> statuses);

    /** Bill amount counted toward today's limit (fees not included, A-03). */
    default BigDecimal sumSpentSince(Long customerId, LocalDateTime since) {
        return sumBillAmountSince(customerId, since, DAILY_LIMIT_STATUSES);
    }

    /** Velocity (FR-19): payments the customer started since the given time. */
    long countByCustomerIdAndCreatedAtAfter(Long customerId, LocalDateTime since);
}
