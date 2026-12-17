package com.paylink.billers.application;

/** The service does not exist, or it or its biller is disabled. */
public class ServiceNotAvailableException extends RuntimeException {

    public ServiceNotAvailableException(Long serviceId) {
        super("Service " + serviceId + " is not available");
    }
}
