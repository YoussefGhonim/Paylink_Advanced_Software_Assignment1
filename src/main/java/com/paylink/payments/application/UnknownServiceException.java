package com.paylink.payments.application;

/**
 * The service does not exist or has no biller.
 */
public class UnknownServiceException extends RuntimeException {

    public UnknownServiceException(Long serviceId) {
        super("Unknown service " + serviceId);
    }
}
