package com.paylink.fees.domain;

/**
 * Factory pattern: turns a saved fee rule into the matching fee strategy
 * from cycle 1. A new fee type needs one new case here and one new
 * strategy class; the payment code does not change.
 */
public final class FeeStrategyFactory {

    private FeeStrategyFactory() {
    }

    public static FeeStrategy create(FeeRule rule) {

        if (rule == null) {
            throw new IllegalArgumentException("Fee rule is required");
        }

        return switch (rule.getFeeType()) {
            case FIXED -> new FixedFeeStrategy(rule.getFixedAmount());
            case PERCENTAGE -> new PercentageFeeStrategy(
                    rule.getPercentage(), rule.getMinFee());
            case TIERED -> new TieredFeeStrategy(
                    rule.getTierThreshold(),
                    rule.getFeeBelowThreshold(),
                    rule.getFeeAboveThreshold());
        };
    }
}
