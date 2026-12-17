package com.paylink.reconciliation.application;

import com.paylink.reconciliation.domain.SettlementLine;

import java.time.LocalDate;
import java.util.List;

/** Event "a settlement file was received". It carries the lines, so the listener needs nothing else. */
public record SettlementFileEvent(Long fileId, Long billerId, LocalDate settlementDate, boolean complete,
                                  List<SettlementLine> lines) {
}
