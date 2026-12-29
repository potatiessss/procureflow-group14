package com.procureflow.notification.repository;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.AuditLog;
import com.procureflow.notification.impl.AuditRepository;

import java.time.LocalDateTime;
import java.util.List;

// Bridges notification-component's plain AuditRepository to Spring Data JPA.
public class JpaAuditRepositoryAdapter implements AuditRepository {

    private final AuditLogJpaRepository auditLogJpaRepository;

    public JpaAuditRepositoryAdapter(AuditLogJpaRepository auditLogJpaRepository) {
        this.auditLogJpaRepository = auditLogJpaRepository;
    }

    @Override
    public void save(AuditEntry entry) {
        auditLogJpaRepository.save(AuditLog.fromAuditEntry(entry));
    }

    @Override
    public List<AuditEntry> findByEntity(String entityType, Long entityId) {
        return toAuditEntries(auditLogJpaRepository
                .findByEntityTypeAndEntityIdOrderByRecordedAtAscIdAsc(entityType, entityId));
    }

    @Override
    public List<AuditEntry> findAllBefore(LocalDateTime periodEnd) {
        return toAuditEntries(auditLogJpaRepository.findByRecordedAtLessThanOrderByRecordedAtAscIdAsc(periodEnd));
    }

    // Converts table rows to the AuditEntry records that the service returns.
    private List<AuditEntry> toAuditEntries(List<AuditLog> auditLogs) {
        return auditLogs.stream().map(AuditLog::toAuditEntry).toList();
    }
}
