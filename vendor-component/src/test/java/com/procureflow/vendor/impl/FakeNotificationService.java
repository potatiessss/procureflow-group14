package com.procureflow.vendor.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** In-memory fake standing in for Module 4 until the real NotificationService exists. */
public class FakeNotificationService implements NotificationService {

    public final List<AuditEntry> auditTrail = new ArrayList<>();
    public final List<String> alerts = new ArrayList<>();

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        alerts.add(eventType + "|" + recipientRole + "|" + message);
    }

    @Override
    public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        auditTrail.add(new AuditEntry(entityType, entityId, action, actor, detail, LocalDateTime.now()));
    }

    @Override
    public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        return auditTrail.stream()
                .filter(entry -> entry.entityType().equals(entityType) && entry.entityId().equals(entityId))
                .toList();
    }
}
