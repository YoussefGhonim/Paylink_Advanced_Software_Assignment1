package com.paylink.billers.integration.electroco.v2;

/** ElectroCo v2 bill: amount due in piasters. */
public record V2Bill(String meterId, long duePiasters, String currency) {
}
