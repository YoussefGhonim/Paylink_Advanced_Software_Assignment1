package com.paylink.fees.application;

import com.paylink.fees.domain.FeePolicy;
import com.paylink.fees.domain.FeePromotion;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.domain.FeeStrategy;
import com.paylink.fees.domain.FeeStrategyFactory;
import com.paylink.fees.domain.Promotion;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Quotes the fee for a payment from the rules saved in the database.
 * Rules are read on every quote, so an admin's change applies to the
 * next payment without a restart (FR-24).
 */
@Service
public class FeeService {

    private final FeeRuleRepository feeRuleRepository;
    private final FeePromotionRepository promotionRepository;
    private final FeePolicy feePolicy = new FeePolicy();

    public FeeService(
            FeeRuleRepository feeRuleRepository,
            FeePromotionRepository promotionRepository) {

        this.feeRuleRepository = feeRuleRepository;
        this.promotionRepository = promotionRepository;
    }

    @Transactional(readOnly = true)
    public BigDecimal quoteFee(
            Long serviceId,
            String billerCode,
            BigDecimal billAmount,
            LocalDate date) {

        FeeRule rule = feeRuleRepository
                .findByServiceIdAndActiveTrue(serviceId)
                .orElseThrow(() -> new FeeRuleNotFoundException(serviceId));

        FeeStrategy strategy = FeeStrategyFactory.create(rule);

        List<Promotion> promotions = promotionRepository
                .findByBillerCodeAndActiveTrue(billerCode)
                .stream()
                .map(FeePromotion::toPromotion)
                .toList();

        return feePolicy.calculateFee(strategy, billAmount, billerCode, date, promotions);
    }
}
