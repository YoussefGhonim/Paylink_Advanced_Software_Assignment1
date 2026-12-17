package com.paylink.fees.application;

/**
 * Thrown when a service has no active fee rule, so no fee can be quoted.
 */
public class FeeRuleNotFoundException extends RuntimeException {

    public FeeRuleNotFoundException(Long serviceId) {
        super("No active fee rule for service " + serviceId);
    }
}
