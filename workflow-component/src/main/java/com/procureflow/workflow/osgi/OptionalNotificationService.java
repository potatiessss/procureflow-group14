package com.procureflow.workflow.osgi;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;

import java.util.List;
import java.util.function.Supplier;
import java.util.logging.Logger;

/** Lets this bundle keep working while Module 4 is stopped. Every call reads the current reference again. */
class OptionalNotificationService implements NotificationService {

    private static final Logger log = Logger.getLogger(OptionalNotificationService.class.getName());

    private final Supplier<NotificationService> reference;

    OptionalNotificationService(Supplier<NotificationService> reference) {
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
    public void sendReminder(String approver, List<PendingTask> pendingTasks) {
        NotificationService service = reference.get();
        if (service == null) {
            log.warning("NotificationService not available - skipping reminder for " + approver);
            return;
        }
        service.sendReminder(approver, pendingTasks);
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
        return service == null ? List.of() : service.getAuditTrail(entityType, entityId);
    }
}
