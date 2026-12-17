package com.paylink.reconciliation.application;

import com.paylink.reconciliation.domain.ReconciliationItem;
import com.paylink.reconciliation.domain.ReconciliationResult;

import java.math.BigDecimal;

/** One line of the reconciliation report. */
public record ReconciliationItemView(Long id, Long paymentId, String billerReference, BigDecimal billerAmount,
                                     String billerStatus, ReconciliationResult result, String notes) {

    public static ReconciliationItemView from(ReconciliationItem item) {
        return new ReconciliationItemView(item.getId(), item.getPaymentId(), item.getBillerReference(),
                item.getBillerAmount(), item.getBillerStatus(), item.getResult(), item.getNotes());
    }
}
