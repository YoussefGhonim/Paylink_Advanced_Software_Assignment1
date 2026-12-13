package com.paylink.billers.integration.electroco.v2;

/** ElectroCo v2 payment request: new field names, amount in piasters. */
public record V2PaymentRequest(String meterId, long amountPiasters, String clientReference) {
}
