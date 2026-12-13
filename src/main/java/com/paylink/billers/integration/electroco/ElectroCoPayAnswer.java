package com.paylink.billers.integration.electroco;

/** ElectroCo's JSON answer: status PAID with a receipt number, or REJECTED with an error code. */
public record ElectroCoPayAnswer(String reference, String status, String receiptNumber, String errorCode) {
}
