package com.paylink.reconciliation.infrastructure;

import com.paylink.reconciliation.domain.SettlementFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface SettlementFileRepository extends JpaRepository<SettlementFile, Long> {

    List<SettlementFile> findBySettlementDateOrderByIdAsc(LocalDate settlementDate);
}
