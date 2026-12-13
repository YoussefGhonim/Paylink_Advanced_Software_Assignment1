package com.paylink.billers.mock.topupnet;

/**
 * TopUpNet's answer, right away (ACCEPTED or REJECTED) and later in the
 * callback or a status check (SUCCESS or FAILED).
 */
public record TopUpStatus(String reference, String transactionId, String status, String reason) {

    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";
    public static final String SUCCESS = "SUCCESS";
    public static final String FAILED = "FAILED";

    public boolean isFinal() {
        return SUCCESS.equals(status) || FAILED.equals(status) || REJECTED.equals(status);
    }
}
