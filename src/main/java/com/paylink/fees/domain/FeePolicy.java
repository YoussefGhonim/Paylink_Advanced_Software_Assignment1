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

        BigDecimal normalFee = strategy.calculate(amount);

        for (Promotion promotion : promotions) {
            if (promotion.appliesTo(billerCode, date)) {
                return promotion.getFeeOverride();
            }
        }

        return normalFee;
    }
}
