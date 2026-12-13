package com.paylink.billers.mock.electroco;

/**
 * ElectroCo's JSON answer to a payment: status PAID with a receipt number,
 * or REJECTED with an error code.
 */
public record ElectroCoPaymentReply(String reference, String status, String receiptNumber, String errorCode) {

    public static final String PAID = "PAID";
    public static final String REJECTED = "REJECTED";

    static ElectroCoPaymentReply paid(String reference, String receiptNumber) {
        return new ElectroCoPaymentReply(reference, PAID, receiptNumber, null);
    }

    static ElectroCoPaymentReply rejected(String reference, String errorCode) {
        return new ElectroCoPaymentReply(reference, REJECTED, null, errorCode);
    }

    public boolean isPaid() {
        return PAID.equals(status);
    }
}
