package com.paylink.billers.integration;

/** No adapter exists for this biller code. */
public class UnknownBillerException extends RuntimeException {

    public UnknownBillerException(String billerCode) {
        super("No integration for biller " + billerCode);
    }
}
