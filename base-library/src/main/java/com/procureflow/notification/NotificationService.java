package com.procureflow.notification;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;


public interface NotificationService {

    // tells every user with the given role that an event has happened, for example VENDOR_APPROVED.
    void sendAlert(String eventType, String recipientRole, String message);

    // saves who did what to which record.
    void recordAudit(String entityType, Long entityId, String action, String actor, String detail);

    // every audit entry of one record, oldest first.
    List<AuditEntry> getAuditTrail(String entityType, Long entityId);

    // called by Module 5 with the approval tasks of one approver that have waited longer than the reminder threshold.
    default void sendReminder(String approver, List<PendingTask> pendingTasks) {
        // No-op by default, like the existing fallbacks for sendAlert.
    }

    // the alerts addressed to this user or to the user's role, newest first, each with this user's own read status.
    default List<UserNotification> getNotifications(String username) {
        throw notAvailable();
    }

    // marks the alert as READ for this user only; other recipients are not affected.
    default void markAsRead(Long alertId, String username) {
        throw notAvailable();
    }

    // creates or updates the alert rule for this event type and role.
    default void saveAlertRule(String eventType, String recipientRole, String messageTemplate, boolean active) {
        throw notAvailable();
    }

    // cycle time per stage and the bottleneck stage for the date range, for all request types.
    default CycleTimeReport getCycleTimeReport(LocalDate startDate, LocalDate endDate) {
        return getCycleTimeReport(startDate, endDate, null);
    }

    // the same report for entity type used in {@link #recordAudit}, for example VENDOR. A null request type means all of them.
    default CycleTimeReport getCycleTimeReport(LocalDate startDate, LocalDate endDate, String requestType) {
        throw notAvailable();
    }

    // builds the monthly process report for a finished month.
    default MonthlyProcessReport exportMonthlyReport(YearMonth month) {
        throw notAvailable();
    }

    // The error given when an implementation does not provide the operation. For error handling and testing purposes.
    private static UnsupportedOperationException notAvailable() {
        return new UnsupportedOperationException("Module 4 (NotificationService) is not available");
    }
}
