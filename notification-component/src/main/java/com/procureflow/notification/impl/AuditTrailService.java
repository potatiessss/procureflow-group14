package com.procureflow.notification.impl;

import com.procureflow.notification.AuditEntry;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

// Records and reads the audit trail.
class AuditTrailService {

    private final AuditRepository auditRepository;
    private final Clock clock;

    AuditTrailService(AuditRepository auditRepository, Clock clock) {
        this.auditRepository = auditRepository;
        this.clock = clock;
    }

    // Checks the required values, adds the current time and saves the entry.
    void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        requireEntity(entityType, entityId);
        NotificationValidator.requireText(action, "Action");
        NotificationValidator.requireText(actor, "Actor");

        auditRepository.save(new AuditEntry(entityType, entityId, action, actor, detail, LocalDateTime.now(clock)));
    }

    // Returns every entry of one record, oldest first.
    List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        requireEntity(entityType, entityId);
        return auditRepository.findByEntity(entityType, entityId);
    }

    // Refuses a missing entity type or entity ID.
    private void requireEntity(String entityType, Long entityId) {
        NotificationValidator.requireText(entityType, "Entity type");
        if (entityId == null) {
            throw new IllegalArgumentException("Entity ID is required");
        }
    }
}
