package com.procureflow.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * One row of the audit_logs table. {@link AuditEntry} is a record, which JPA cannot save, 
 * so an AuditEntry is converted to an AuditLog before it is saved and converted back when it is read. 
 * There are no setters because audit records must never be changed.
 */
@Entity
@Table(name = "audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private String entityType;

    @Column(nullable = false, updatable = false)
    private Long entityId;

    @Column(nullable = false, updatable = false)
    private String action;

    @Column(nullable = false, updatable = false)
    private String actor;

    @Column(updatable = false, columnDefinition = "TEXT")
    private String detail;

    @Column(nullable = false, updatable = false)
    private LocalDateTime recordedAt;

    // Creates the table row for an audit entry.
    public static AuditLog fromAuditEntry(AuditEntry auditEntry) {
        AuditLog auditLog = new AuditLog();
        auditLog.entityType = auditEntry.entityType();
        auditLog.entityId = auditEntry.entityId();
        auditLog.action = auditEntry.action();
        auditLog.actor = auditEntry.actor();
        auditLog.detail = auditEntry.detail();
        auditLog.recordedAt = auditEntry.timestamp();
        return auditLog;
    }

    // Converts this table row back to the AuditEntry that the other modules use.
    public AuditEntry toAuditEntry() {
        return new AuditEntry(entityType, entityId, action, actor, detail, recordedAt);
    }
}
