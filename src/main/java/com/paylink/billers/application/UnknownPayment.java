package com.paylink.billers.application;

/** A payment in state Unknown that is due to be asked about again. */
public record UnknownPayment(Long id, String reference, Long serviceId, int retryCount, long version) {
}
