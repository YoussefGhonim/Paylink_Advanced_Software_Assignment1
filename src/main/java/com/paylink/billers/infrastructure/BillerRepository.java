package com.paylink.billers.infrastructure;

import com.paylink.billers.domain.Biller;
import com.paylink.billers.domain.CatalogStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BillerRepository extends JpaRepository<Biller, Long> {

    Optional<Biller> findByCode(String code);

    /** Billers with the given status, sorted by name (the customer catalog uses ACTIVE). */
    List<Biller> findByStatusOrderByNameAsc(CatalogStatus status);
}
