package com.procureflow.notification;

import java.util.List;

/**
 * Module 4 (Notification, Audit & Process Analytics) business contract.
 */
public interface NotificationService {

    void sendAlert(String eventType, String recipientRole, String message);

    void recordAudit(String entityType, Long entityId, String action, String actor, String detail);

    List<AuditEntry> getAuditTrail(String entityType, Long entityId);

    // Other methods to be added by the module owner.
}
