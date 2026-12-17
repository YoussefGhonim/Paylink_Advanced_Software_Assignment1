package com.paylink.payments.application;

/**
 * The same idempotency key was already used for a different payment request (FR-10, A-05).
 */
public class IdempotencyConflictException extends RuntimeException {

    public IdempotencyConflictException(String idempotencyKey) {
        super("Idempotency key " + idempotencyKey + " was already used with different payment data");
    }
}
