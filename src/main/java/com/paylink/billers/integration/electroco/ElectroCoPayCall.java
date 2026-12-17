package com.paylink.billers.integration.electroco;

import java.math.BigDecimal;

/** A payment request in ElectroCo's JSON format (version 1). */
public record ElectroCoPayCall(String meterNumber, BigDecimal amount, String reference) {
}
