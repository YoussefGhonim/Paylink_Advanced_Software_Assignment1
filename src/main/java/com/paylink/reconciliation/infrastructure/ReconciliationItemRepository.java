package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.domain.ReconciliationItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReconciliationItemRepository extends JpaRepository<ReconciliationItem, Long> {

    boolean existsBySettlementFileId(Long settlementFileId);

    List<ReconciliationItem> findBySettlementFileIdOrderByIdAsc(Long settlementFileId);
}
