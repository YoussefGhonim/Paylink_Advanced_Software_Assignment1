package com.paylink.billers.application;

/** The biller did not answer the inquiry in time; nothing was paid, the customer can try again. */
public class BillerUnavailableException extends RuntimeException {

    public BillerUnavailableException(String billerCode) {
        super(billerCode + " is not answering right now, please try again later");
    }
}
