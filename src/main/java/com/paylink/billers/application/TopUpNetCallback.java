package com.paylink.billers.application;

/** The JSON TopUpNet sends to PayLink's callback URL when a recharge ends. */
public record TopUpNetCallback(String reference, String transactionId, String status, String reason) {
}
