package com.procureflow.notification.impl;

import com.procureflow.notification.AuditEntry;

import java.time.LocalDateTime;
import java.util.List;

// Audit entries can only be added and read, so there is no update or delete here.
public interface AuditRepository {

    // Adds one audit entry.
    void save(AuditEntry entry);

    // All entries of one record, oldest first.
    List<AuditEntry> findByEntity(String entityType, Long entityId);

    // All entries of every record before periodEnd (exclusive), oldest first.
    List<AuditEntry> findAllBefore(LocalDateTime periodEnd);
}
