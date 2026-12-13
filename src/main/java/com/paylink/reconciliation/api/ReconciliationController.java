package com.paylink.reconciliation.api;

import com.paylink.payments.api.CurrentUserProvider;
import com.paylink.reconciliation.application.ReconciliationReport;
import com.paylink.reconciliation.application.ReconciliationService;
import com.paylink.reconciliation.application.SettlementFileView;
import com.paylink.reconciliation.application.SettlementService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Settlement upload and the daily reconciliation report (FR-26). Support / admin / finance only. */
@RestController
@RequestMapping("/api/support/reconciliation")
public class ReconciliationController {

    private final SettlementService settlementService;
    private final ReconciliationService reconciliationService;
    private final CurrentUserProvider currentUserProvider;

    public ReconciliationController(SettlementService settlementService,
                                    ReconciliationService reconciliationService,
                                    CurrentUserProvider currentUserProvider) {
        this.settlementService = settlementService;
        this.reconciliationService = reconciliationService;
        this.currentUserProvider = currentUserProvider;
    }

    /** Body: the CSV text, one "reference,amount,status" per line. */
    @PostMapping(value = "/settlement-files", consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<SettlementFileView> upload(
            @RequestParam String billerCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "true") boolean complete,
            @RequestParam(required = false) String fileName,
            @RequestBody String csv,
            Authentication authentication) {

        Long userId = currentUserProvider.current(authentication).userId();
        SettlementFileView file = settlementService.receive(userId, billerCode, date, complete, fileName, csv);
        return ResponseEntity.status(HttpStatus.CREATED).body(file);
    }

    @GetMapping("/settlement-files")
    public List<SettlementFileView> files(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return reconciliationService.filesOf(date);
    }

    @GetMapping("/settlement-files/{id}/report")
    public ReconciliationReport report(@PathVariable Long id) {
        return reconciliationService.report(id);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }
}
