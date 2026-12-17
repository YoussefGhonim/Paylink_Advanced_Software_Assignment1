package com.paylink.reconciliation.domain;

import com.paylink.payments.domain.PaymentStatus;

import java.math.BigDecimal;

/** What reconciliation needs to know about one PayLink payment (read from Member 2's payments). */
public record PaymentRecord(Long id, String reference, PaymentStatus status, BigDecimal billAmount) {
}
