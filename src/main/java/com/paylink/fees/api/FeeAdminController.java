package com.paylink.fees.api;

import com.paylink.fees.application.FeeAdminService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin endpoints for fees and promotions (FR-16, FR-24).
 * Only ADMIN users reach them (PaymentSecurityConfig).
 */
@RestController
@RequestMapping("/api/admin")
public class FeeAdminController {

    private final FeeAdminService feeAdminService;

    public FeeAdminController(FeeAdminService feeAdminService) {
        this.feeAdminService = feeAdminService;
    }

    /** POST /api/admin/fee-rules: replaces the service's fee, keeps the old rule as history. */
    @PostMapping("/fee-rules")
    public FeeRuleResponse replaceFeeRule(@Valid @RequestBody FeeRuleRequest request) {
        return FeeRuleResponse.from(feeAdminService.replaceFeeRule(request.toFeeRule()));
    }

    /** GET /api/admin/fee-rules/{serviceId}: the fee rule in force. */
    @GetMapping("/fee-rules/{serviceId}")
    public FeeRuleResponse activeRule(@PathVariable("serviceId") Long serviceId) {
        return FeeRuleResponse.from(feeAdminService.activeRule(serviceId));
    }

    /** POST /api/admin/promotions: a zero-fee (or lower-fee) period for a biller. */
    @PostMapping("/promotions")
    public PromotionResponse createPromotion(@Valid @RequestBody PromotionRequest request) {
        return PromotionResponse.from(feeAdminService.createPromotion(request.toPromotion()));
    }
}
