package com.paylink.audit.infrastructure;

import com.paylink.audit.domain.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(
            String entityType, Long entityId);

    List<AuditLog> findByActorIdOrderByCreatedAtDesc(
            Long actorId);
}
