package com.paylink.fees.application;

import com.paylink.fees.domain.FeePromotion;
import com.paylink.fees.domain.FeeRule;
import com.paylink.fees.infrastructure.FeePromotionRepository;
import com.paylink.fees.infrastructure.FeeRuleRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Admin changes to fees (FR-24). The next quote uses them, no restart.
 */
@Service
public class FeeAdminService {

    private final FeeRuleRepository feeRuleRepository;
    private final FeePromotionRepository promotionRepository;

    public FeeAdminService(
            FeeRuleRepository feeRuleRepository,
            FeePromotionRepository promotionRepository) {

        this.feeRuleRepository = feeRuleRepository;
        this.promotionRepository = promotionRepository;
    }

    /**
     * Makes newRule the service's fee. The old rule is kept as history but
     * deactivated first (saveAndFlush), because the database allows only one
     * active rule per service.
     */
    @Transactional
    public FeeRule replaceFeeRule(FeeRule newRule) {

        if (newRule == null) {
            throw new IllegalArgumentException("Fee rule is required");
        }

        feeRuleRepository.findByServiceIdAndActiveTrue(newRule.getServiceId())
                .ifPresent(oldRule -> {
                    oldRule.deactivate();
                    feeRuleRepository.saveAndFlush(oldRule);
                });

        return feeRuleRepository.save(newRule);
    }

    @Transactional(readOnly = true)
    public FeeRule activeRule(Long serviceId) {

        return feeRuleRepository.findByServiceIdAndActiveTrue(serviceId)
                .orElseThrow(() -> new FeeRuleNotFoundException(serviceId));
    }

    @Transactional
    public FeePromotion createPromotion(FeePromotion promotion) {

        if (promotion == null) {
            throw new IllegalArgumentException("Promotion is required");
        }

        return promotionRepository.save(promotion);
    }
}
