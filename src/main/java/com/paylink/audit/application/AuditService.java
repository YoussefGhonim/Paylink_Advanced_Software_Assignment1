package com.paylink.audit.application;

import com.paylink.audit.domain.AuditLog;
import com.paylink.audit.infrastructure.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void recordAction(Long actorId,
                             String action,
                             String entityType,
                             Long entityId,
                             String reason,
                             String oldValue,
                             String newValue) {

        AuditLog auditLog = new AuditLog(
                actorId,
                action,
                entityType,
                entityId,
                reason,
                oldValue,
                newValue
        );

        auditLogRepository.save(auditLog);
    }
}
