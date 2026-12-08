package com.paylink.accounts.application;

public class InsufficientFundsException
        extends IllegalStateException {

    public InsufficientFundsException(String message) {
        super(message);
    }
}
