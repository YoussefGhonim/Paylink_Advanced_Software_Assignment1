package com.paylink.billers.mock.electroco;

import java.math.BigDecimal;

/** ElectroCo's JSON answer to a bill inquiry (amounts in pounds, version 1). */
public record ElectroCoBill(String meterNumber, BigDecimal amountDue, String currency) {
}
