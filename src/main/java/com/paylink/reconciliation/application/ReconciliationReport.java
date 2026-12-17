package com.paylink.reconciliation.application;

import com.paylink.reconciliation.domain.ReconciliationResult;

import java.util.List;
import java.util.Map;

/** The daily reconciliation report of one settlement file (FR-26). */
public record ReconciliationReport(SettlementFileView file, Map<ReconciliationResult, Long> totals,
                                   long needsReview, List<ReconciliationItemView> items) {
}
