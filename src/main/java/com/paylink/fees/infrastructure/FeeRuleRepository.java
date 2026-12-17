package com.paylink.fees.infrastructure;

import com.paylink.fees.domain.FeeRule;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FeeRuleRepository extends JpaRepository<FeeRule, Long> {

    /** The fee rule currently in force for a service (at most one is active). */
    Optional<FeeRule> findByServiceIdAndActiveTrue(Long serviceId);
}
