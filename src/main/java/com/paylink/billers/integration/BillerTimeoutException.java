package com.paylink.billers.integration;

/**
 * The biller did not answer in time (10 seconds) or could not be reached.
 * PayLink cannot know whether the payment went through, so it becomes
 * Unknown and is asked about again later (FR-13).
 */
public class BillerTimeoutException extends RuntimeException {

    public BillerTimeoutException(String billerCode, Throwable cause) {
        super(billerCode + " did not answer in time", cause);
    }
}
