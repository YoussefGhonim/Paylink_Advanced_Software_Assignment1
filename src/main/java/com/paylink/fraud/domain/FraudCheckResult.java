package com.paylink.fraud.domain;

public record FraudCheckResult(
        boolean approved,
        String reason,
        boolean suspendAccount) {
}
