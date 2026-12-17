package com.paylink.billers.application;

/** The biller does not know this meter or account. */
public class BillNotFoundException extends RuntimeException {

    public BillNotFoundException(String message) {
        super(message);
    }
}
