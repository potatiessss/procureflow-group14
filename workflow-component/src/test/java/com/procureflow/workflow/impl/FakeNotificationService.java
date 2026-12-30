package com.procureflow.workflow.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Remembers what Module 5 sent to Module 4. */
class FakeNotificationService implements NotificationService {

    record SentAlert(String eventType, String recipientRole, String message) {
    }

    record SentReminder(String approver, List<PendingTask> tasks) {
    }

    final List<SentAlert> alerts = new ArrayList<>();
    final List<SentReminder> reminders = new ArrayList<>();
    final List<AuditEntry> audit = new ArrayList<>();

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        alerts.add(new SentAlert(eventType, recipientRole, message));
    }

    @Override
    public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        audit.add(new AuditEntry(entityType, entityId, action, actor, detail, LocalDateTime.now()));
    }

    @Override
    public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        return audit.stream()
                .filter(entry -> entry.entityType().equals(entityType) && entry.entityId().equals(entityId))
                .toList();
    }

    @Override
    public void sendReminder(String approver, List<PendingTask> pendingTasks) {
        reminders.add(new SentReminder(approver, pendingTasks));
    }

    boolean hasAlert(String eventType, String recipientRole) {
        return alerts.stream().anyMatch(alert ->
                alert.eventType().equals(eventType) && alert.recipientRole().equals(recipientRole));
    }
}
