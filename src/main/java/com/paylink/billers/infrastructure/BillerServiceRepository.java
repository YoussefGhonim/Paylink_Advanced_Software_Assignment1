package com.paylink.billers.infrastructure;

import com.paylink.billers.domain.BillerService;

import org.springframework.data.jpa.repository.JpaRepository;

public interface BillerServiceRepository extends JpaRepository<BillerService, Long> {
}
