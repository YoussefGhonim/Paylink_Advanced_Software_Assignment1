package com.paylink.billers.application;

/** A callback that cannot be trusted or understood: wrong signature, unknown status or payment. */
public class InvalidCallbackException extends RuntimeException {

    public InvalidCallbackException(String message) {
        super(message);
    }
}
