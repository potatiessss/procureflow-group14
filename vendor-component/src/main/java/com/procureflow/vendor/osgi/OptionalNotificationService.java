package com.procureflow.vendor.osgi;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;

import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Logger;

/** Same dynamic-optional pattern as {@link OptionalWorkflowService}, for Module 4's NotificationService. */
public class OptionalNotificationService implements NotificationService {

    private static final Logger log = Logger.getLogger(OptionalNotificationService.class.getName());

    private final Supplier<NotificationService> reference;

    public OptionalNotificationService(Supplier<NotificationService> reference) {
        this.reference = reference;
    }

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        NotificationService service = reference.get();
        if (service == null) {
            log.warning("NotificationService not available - skipping alert " + eventType);
            return;
        }
        service.sendAlert(eventType, recipientRole, message);
    }

    @Override
    public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        NotificationService service = reference.get();
        if (service == null) {
            log.warning("NotificationService not available - skipping audit " + action + " on " + entityType + " " + entityId);
            return;
        }
        service.recordAudit(entityType, entityId, action, actor, detail);
    }

    @Override
    public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        NotificationService service = reference.get();
        if (service == null) {
            log.warning("NotificationService not available - returning empty audit trail");
            return List.of();
        }
        return service.getAuditTrail(entityType, entityId);
    }
}
