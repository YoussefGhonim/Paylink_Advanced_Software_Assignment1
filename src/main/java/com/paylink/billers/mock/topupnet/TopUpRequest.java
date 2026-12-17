package com.paylink.billers.mock.topupnet;

import java.math.BigDecimal;

/** What TopUpNet expects when PayLink asks for a recharge (JSON). */
public record TopUpRequest(String phoneNumber, BigDecimal amount, String reference, String callbackUrl) {
}
