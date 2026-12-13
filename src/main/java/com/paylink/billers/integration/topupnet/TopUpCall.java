package com.paylink.billers.integration.topupnet;

import java.math.BigDecimal;

/** A recharge request in TopUpNet's JSON format, with the URL it must call back. */
public record TopUpCall(String phoneNumber, BigDecimal amount, String reference, String callbackUrl) {
}
