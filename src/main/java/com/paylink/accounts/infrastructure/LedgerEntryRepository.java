package com.paylink.accounts.infrastructure;

import com.paylink.accounts.domain.LedgerEntry;
import com.paylink.accounts.domain.BalanceBucket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface LedgerEntryRepository
        extends JpaRepository<LedgerEntry, Long> {

    @Query("""
            SELECT COALESCE(SUM(e.amount), 0)
            FROM LedgerEntry e
            WHERE e.walletId = :walletId
            AND e.bucket = :bucket
            """)
    BigDecimal calculateBalance(
            @Param("walletId") Long walletId,
            @Param("bucket") BalanceBucket bucket);

    List<LedgerEntry>
            findByWalletIdOrderByCreatedAtDescIdDesc(
                    Long walletId);

    List<LedgerEntry>
            findByPaymentIdOrderByCreatedAtAscIdAsc(
                    Long paymentId);

             Optional<LedgerEntry> findByFundingReference(
        String fundingReference);
}

