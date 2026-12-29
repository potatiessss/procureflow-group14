package com.procureflow.notification.impl;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertRead;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.ReminderLog;

import java.time.LocalDateTime;
import java.util.List;

// Stores alerts, who has read them, and when each approval task was last reminded.
public interface NotificationRepository {

    // Saves an alert and gives it an ID.
    Alert saveAlert(Alert alert);

    // Alerts sent to this role or to this username, newest first. The role may be null.
    List<Alert> findAlertsFor(String role, String username);

    // Counts alerts sent from periodStart (inclusive) up to periodEnd (exclusive).
    int countAlerts(AlertType type, LocalDateTime periodStart, LocalDateTime periodEnd);

    // Saves that one user has read one alert.
    AlertRead saveRead(AlertRead read);

    // Everything this user has marked as read.
    List<AlertRead> findReadsByUsername(String username);

    // Saves that an approver was reminded about one task.
    ReminderLog saveReminderLog(ReminderLog reminderLog);

    // True if the approver was already reminded about this task at or after the given time.
    boolean wasRemindedSince(Long approvalRequestId, String approver, LocalDateTime since);
}
