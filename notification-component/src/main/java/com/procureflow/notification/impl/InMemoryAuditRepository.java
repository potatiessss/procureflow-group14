package com.procureflow.notification.impl;

import com.procureflow.notification.AuditEntry;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// Keeps the audit entries in memory. Used by the unit tests.
public class InMemoryAuditRepository implements AuditRepository {

    private final List<AuditEntry> auditEntries = new CopyOnWriteArrayList<>();

    @Override
    public void save(AuditEntry entry) {
        auditEntries.add(entry);
    }

    @Override
    public List<AuditEntry> findByEntity(String entityType, Long entityId) {
        return auditEntries.stream()
                .filter(entry -> entry.entityType().equals(entityType) && entry.entityId().equals(entityId))
                .sorted(Comparator.comparing(AuditEntry::timestamp))
                .toList();
    }

    @Override
    public List<AuditEntry> findAllBefore(LocalDateTime periodEnd) {
        return auditEntries.stream()
                .filter(entry -> entry.timestamp().isBefore(periodEnd))
                .sorted(Comparator.comparing(AuditEntry::timestamp))
                .toList();
    }
}
