package com.paylink.billers.integration.electroco.v2;

/** ElectroCo v2 payment answer: result ACCEPTED with a receipt id, or DECLINED with a code. */
public record V2PaymentResult(String clientReference, String result, String receiptId, String declineCode) {
}
