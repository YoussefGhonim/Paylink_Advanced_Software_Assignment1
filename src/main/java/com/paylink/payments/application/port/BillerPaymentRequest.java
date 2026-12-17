package com.paylink.payments.application.port;

import java.math.BigDecimal;

/**
 * What PayLink sends to a biller for one payment.
 */
public record BillerPaymentRequest(
        String paymentReference,
        String billerCode,
        Long serviceId,
        String inputData,
        BigDecimal billAmount) {
}
