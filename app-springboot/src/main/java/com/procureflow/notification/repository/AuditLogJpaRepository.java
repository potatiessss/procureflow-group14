package com.procureflow.notification.repository;

import com.procureflow.notification.AuditLog;
import org.springframework.data.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Extends the bare Repository instead of JpaRepository on purpose: 
 * JpaRepository would add delete methods, and audit entries must never be deleted.
 */
@org.springframework.stereotype.Repository
public interface AuditLogJpaRepository extends Repository<AuditLog, Long> {

    // Adds one row to audit_logs.
    AuditLog save(AuditLog auditLog);

    // All rows of one record, oldest first. Spring creates the query from the method name.
    List<AuditLog> findByEntityTypeAndEntityIdOrderByRecordedAtAscIdAsc(String entityType, Long entityId);

    // All rows before the given time, oldest first.
    List<AuditLog> findByRecordedAtLessThanOrderByRecordedAtAscIdAsc(LocalDateTime periodEnd);
}
