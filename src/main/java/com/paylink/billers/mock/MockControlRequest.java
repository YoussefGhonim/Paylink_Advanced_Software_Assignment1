package com.paylink.billers.mock;

/**
 * New behaviour for one fake biller. Fields left out (null) keep their
 * current value. Example for hard case #2: {"minDelayMillis": 12000,
 * "maxDelayMillis": 12000}.
 */
public record MockControlRequest(
        Long minDelayMillis,
        Long maxDelayMillis,
        Boolean refuseAll,
        Boolean duplicateCallbacks) {
}
