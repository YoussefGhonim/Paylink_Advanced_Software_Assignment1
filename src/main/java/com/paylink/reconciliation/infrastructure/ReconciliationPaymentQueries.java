package com.paylink.reconciliation.infrastructure;

import com.paylink.payments.domain.Payment;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Read-only queries on Member 2's payments and Member 3's billers (no data is changed here). */
public interface ReconciliationPaymentQueries extends Repository<Payment, Long> {

    Optional<Payment> findByReference(String reference);

    @Query(value = "SELECT p.* FROM payments p JOIN biller_services s ON s.id = p.service_id "
            + "WHERE s.biller_id = :billerId AND p.created_at >= :fromTime AND p.created_at < :toTime "
            + "AND p.status IN ('SENT_TO_BILLER', 'COMPLETED', 'FAILED', 'UNKNOWN', 'REFUNDED') "
            + "ORDER BY p.id", nativeQuery = true)
    List<Payment> findSentToBiller(@Param("billerId") Long billerId, @Param("fromTime") LocalDateTime fromTime,
                                   @Param("toTime") LocalDateTime toTime);

    @Query(value = "SELECT id FROM billers WHERE code = :code", nativeQuery = true)
    Optional<Long> findBillerIdByCode(@Param("code") String code);
}
