package com.paylink.billers.integration.topupnet;

/** TopUpNet's JSON answer: ACCEPTED or REJECTED at first, SUCCESS or FAILED later. */
public record TopUpAnswer(String reference, String transactionId, String status, String reason) {
}
