package com.paylink.billers.infrastructure;

import com.paylink.audit.application.AuditService;
import com.paylink.billers.application.CatalogAudit;

import org.springframework.stereotype.Component;

/** Catalog changes go into Member 1's audit_logs table, like every other admin action. */
@Component
public class AuditLogCatalogAudit implements CatalogAudit {

    private final AuditService auditService;

    public AuditLogCatalogAudit(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void record(
            Long adminId, String action, String entityType, Long entityId, String oldValue, String newValue) {
        auditService.recordAction(adminId, action, entityType, entityId, "Biller catalog change", oldValue, newValue);
    }
}
