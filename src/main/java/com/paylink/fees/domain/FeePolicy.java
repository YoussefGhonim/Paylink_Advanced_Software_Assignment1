package com.paylink.fees.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Chooses the final fee: a matching promotion wins,
 * otherwise the biller's normal fee strategy is used.
 */
public class FeePolicy {

    public BigDecimal calculateFee(
            FeeStrategy strategy,
            BigDecimal amount,
            String billerCode,
            LocalDate date,
            List<Promotion> promotions) {

        if (strategy == null || date == null || promotions == null) {
            throw new IllegalArgumentException(
                    "Strategy, date and promotions are required");
        }

        // Always validate the amount, even when a promotion applies
        BigDecimal normalFee = strategy.calculate(amount);

        return promotions.stream()
                .filter(promotion -> promotion.appliesTo(billerCode, date))
                .findFirst()
                .map(Promotion::getFeeOverride)
                .orElse(normalFee);
    }
}
