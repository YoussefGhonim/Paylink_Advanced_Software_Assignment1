package com.paylink.billers.application;

/** A biller with this code already exists. */
public class DuplicateBillerException extends RuntimeException {

    public DuplicateBillerException(String code) {
        super("Biller " + code + " already exists");
    }
}
