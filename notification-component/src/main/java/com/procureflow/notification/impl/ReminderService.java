package com.procureflow.notification.impl;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.ReminderLog;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

// Turns Module 5's list of overdue approval tasks into one reminder per approver.
class ReminderService {

    private static final String REMINDER_EVENT = "PENDING_TASK_REMINDER";

    private final NotificationRepository notificationRepository;
    private final Clock clock;

    ReminderService(NotificationRepository notificationRepository, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.clock = clock;
    }

    // Saves one REMINDER alert that lists every task not yet reminded today.
    void sendReminder(String approver, List<PendingTask> pendingTasks) {
        NotificationValidator.requireText(approver, "Approver");
        if (pendingTasks == null) {
            throw new IllegalArgumentException("Pending tasks are required");
        }

        LocalDateTime remindedAt = LocalDateTime.now(clock);
        LocalDateTime startOfToday = remindedAt.toLocalDate().atStartOfDay();

        List<PendingTask> tasksToRemind = pendingTasks.stream()
                .filter(task -> !notificationRepository.wasRemindedSince(
                        task.approvalRequestId(), approver, startOfToday))
                .toList();
        if (tasksToRemind.isEmpty()) {
            return;
        }

        String taskDescriptions = tasksToRemind.stream()
                .map(task -> describeWaitingTask(task, remindedAt))
                .collect(Collectors.joining("; "));
        notificationRepository.saveAlert(Alert.builder()
                .alertType(AlertType.REMINDER)
                .eventType(REMINDER_EVENT)
                .recipientUsername(approver)
                .message("You have " + tasksToRemind.size() + " pending approval task(s): " + taskDescriptions)
                .sentAt(remindedAt)
                .build());

        tasksToRemind.forEach(task ->
                notificationRepository.saveReminderLog(ReminderLog.builder()
                        .approvalRequestId(task.approvalRequestId())
                        .approver(approver)
                        .remindedAt(remindedAt)
                        .build()));
    }

    // Writes one task as text, for example "VENDOR_ONBOARDING #7 (waiting 26 hours)".
    private String describeWaitingTask(PendingTask task, LocalDateTime remindedAt) {
        long hoursWaiting = Duration.between(task.waitingSince(), remindedAt).toHours();
        return task.requestType() + " #" + task.referenceId() + " (waiting " + hoursWaiting + " hours)";
    }
}
