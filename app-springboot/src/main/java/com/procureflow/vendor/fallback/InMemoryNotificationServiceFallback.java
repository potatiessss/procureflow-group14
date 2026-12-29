package com.procureflow.vendor.fallback;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/** Stands in for Module 4 until the real NotificationService bean exists. */
public class InMemoryNotificationServiceFallback implements NotificationService {

    private static final Logger log = Logger.getLogger(InMemoryNotificationServiceFallback.class.getName());

    private final List<AuditEntry> auditTrail = new CopyOnWriteArrayList<>();

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        log.info("[fallback] ALERT to " + recipientRole + " (" + eventType + "): " + message);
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
