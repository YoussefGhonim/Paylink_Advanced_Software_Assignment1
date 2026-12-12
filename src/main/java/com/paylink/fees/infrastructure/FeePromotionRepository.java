package com.paylink.fees.infrastructure;

import com.paylink.fees.domain.FeePromotion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeePromotionRepository extends JpaRepository<FeePromotion, Long> {

    List<FeePromotion> findByBillerCodeAndActiveTrue(String billerCode);
}
