package com.paylink.billers.mock.electroco;

import java.math.BigDecimal;

/** What ElectroCo expects in a payment request (JSON, version 1). */
public record ElectroCoPaymentRequest(String meterNumber, BigDecimal amount, String reference) {
}
