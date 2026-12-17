package com.paylink.billers.mock.topupnet;

/** A message TopUpNet must send to PayLink's callback URL when a recharge ends. */
public record TopUpCallback(String callbackUrl, TopUpStatus result) {
}
