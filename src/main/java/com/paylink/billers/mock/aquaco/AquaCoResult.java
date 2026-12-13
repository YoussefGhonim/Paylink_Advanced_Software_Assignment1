package com.paylink.billers.mock.aquaco;

import java.util.LinkedHashMap;
import java.util.Map;

/** The outcome of one AquaCo payment, remembered by PayLink's TxnRef. */
record AquaCoResult(String txnRef, String code, String description, String receiptNo) {

    static AquaCoResult paid(String txnRef, String receiptNo) {
        return new AquaCoResult(txnRef, AquaCoSimulator.OK, "Success", receiptNo);
    }

    static AquaCoResult refused(String txnRef, String code, String description) {
        return new AquaCoResult(txnRef, code, description, null);
    }

    /** The XML fields of the answer, in AquaCo's order and with AquaCo's names. */
    Map<String, String> toXmlFields() {

        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("ResultCode", code);
        fields.put("ResultDesc", description);
        fields.put("TxnRef", txnRef);
        fields.put("ReceiptNo", receiptNo);
        return fields;
    }
}
