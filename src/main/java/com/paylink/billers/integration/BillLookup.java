package com.paylink.billers.integration;

import java.math.BigDecimal;

/** A biller's answer to "how much is this bill?", in one shape for every biller. */
public record BillLookup(Status status, BigDecimal amountDue, String message) {

    public enum Status {
        /** The biller knows the account and says how much is due. */
        FOUND,
        /** The biller does not know this meter or account. */
        NOT_FOUND,
        /** This biller has no bills: the customer chooses the amount (mobile recharge). */
        NO_BILL,
        /** The biller did not answer in time; try again later. */
        UNAVAILABLE
    }

    public static BillLookup found(BigDecimal amountDue) {
        return new BillLookup(Status.FOUND, amountDue, null);
    }

    public static BillLookup notFound(String message) {
        return new BillLookup(Status.NOT_FOUND, null, message);
    }

    public static BillLookup noBill() {
        return new BillLookup(Status.NO_BILL, null, null);
    }

    public static BillLookup unavailable() {
        return new BillLookup(Status.UNAVAILABLE, null, null);
    }
}
