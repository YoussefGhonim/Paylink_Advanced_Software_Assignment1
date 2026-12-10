package com.paylink.fees.domain;

import java.math.BigDecimal;

/**
 * Strategy pattern: one way of calculating a service fee.
 * Each fee rule (fixed, percentage, tiered) is its own class.
 */
public interface FeeStrategy {

    BigDecimal calculate(BigDecimal amount);
}
