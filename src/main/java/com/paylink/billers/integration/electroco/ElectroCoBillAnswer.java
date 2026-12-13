package com.paylink.billers.integration.electroco;

import java.math.BigDecimal;

/** ElectroCo's JSON answer to a bill inquiry (amounts in pounds, version 1). */
public record ElectroCoBillAnswer(String meterNumber, BigDecimal amountDue, String currency) {
}
