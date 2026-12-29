package com.procureflow.notification.impl;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertRead;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.ReminderLog;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

// Keeps alerts, read marks and reminder logs in memory. Used by the unit tests.
public class InMemoryNotificationRepository implements NotificationRepository {

    private final Map<Long, Alert> alertsById = new ConcurrentHashMap<>();
    private final Map<Long, AlertRead> readsById = new ConcurrentHashMap<>();
    private final List<ReminderLog> reminderLogs = new CopyOnWriteArrayList<>();
    private final AtomicLong alertIdSequence = new AtomicLong(0);
    private final AtomicLong readIdSequence = new AtomicLong(0);

    @Override
    public Alert saveAlert(Alert alert) {
        if (alert.getId() == null) {
            alert.setId(alertIdSequence.incrementAndGet());
        }
        alertsById.put(alert.getId(), alert);
        return alert;
    }

    @Override
    public List<Alert> findAlertsFor(String role, String username) {
        return alertsById.values().stream()
                .filter(alert -> (role != null && role.equals(alert.getRecipientRole()))
                        || (username != null && username.equals(alert.getRecipientUsername())))
                .sorted(Comparator.comparing(Alert::getSentAt).thenComparing(Alert::getId).reversed())
                .toList();
    }

    @Override
    public int countAlerts(AlertType type, LocalDateTime periodStart, LocalDateTime periodEnd) {
        return (int) alertsById.values().stream()
                .filter(alert -> alert.getAlertType() == type)
                .filter(alert -> !alert.getSentAt().isBefore(periodStart) && alert.getSentAt().isBefore(periodEnd))
                .count();
    }

    @Override
    public AlertRead saveRead(AlertRead read) {
        if (read.getId() == null) {
            read.setId(readIdSequence.incrementAndGet());
        }
        readsById.put(read.getId(), read);
        return read;
    }

    @Override
    public List<AlertRead> findReadsByUsername(String username) {
        return readsById.values().stream()
                .filter(read -> read.getUsername().equals(username))
                .toList();
    }

    @Override
    public ReminderLog saveReminderLog(ReminderLog reminderLog) {
        reminderLogs.add(reminderLog);
        return reminderLog;
    }

    @Override
    public boolean wasRemindedSince(Long approvalRequestId, String approver, LocalDateTime since) {
        return reminderLogs.stream().anyMatch(reminderLog ->
                reminderLog.getApprovalRequestId().equals(approvalRequestId)
                        && reminderLog.getApprover().equals(approver)
                        && !reminderLog.getRemindedAt().isBefore(since));
    }
}
