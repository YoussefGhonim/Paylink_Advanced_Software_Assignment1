package com.paylink.accounts.application;

public class DuplicateAccountException
        extends IllegalArgumentException {

    public DuplicateAccountException(String message) {
        super(message);
    }
}
