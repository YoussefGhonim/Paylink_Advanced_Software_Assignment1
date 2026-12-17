package com.paylink.billers.application;

import java.math.BigDecimal;

/**
 * What a bill inquiry shows before paying (FR-8): the bill amount, PayLink's
 * fee and the total that will be taken from the wallet.
 */
public record BillQuote(
        Long serviceId,
        String billerCode,
        BigDecimal billAmount,
        BigDecimal fee,
        BigDecimal total,
        boolean amountFromBiller) {
}
