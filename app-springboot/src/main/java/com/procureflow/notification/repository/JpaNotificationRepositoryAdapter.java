package com.procureflow.notification.repository;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertRead;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.ReminderLog;
import com.procureflow.notification.impl.NotificationRepository;

import java.time.LocalDateTime;
import java.util.List;

// Bridges notification-component's plain NotificationRepository to Spring Data JPA.
public class JpaNotificationRepositoryAdapter implements NotificationRepository {

    private final AlertJpaRepository alertJpaRepository;
    private final AlertReadJpaRepository alertReadJpaRepository;
    private final ReminderLogJpaRepository reminderLogJpaRepository;

    public JpaNotificationRepositoryAdapter(AlertJpaRepository alertJpaRepository,
                                            AlertReadJpaRepository alertReadJpaRepository,
                                            ReminderLogJpaRepository reminderLogJpaRepository) {
        this.alertJpaRepository = alertJpaRepository;
        this.alertReadJpaRepository = alertReadJpaRepository;
        this.reminderLogJpaRepository = reminderLogJpaRepository;
    }

    @Override
    public Alert saveAlert(Alert alert) {
        return alertJpaRepository.save(alert);
    }

    @Override
    public List<Alert> findAlertsFor(String role, String username) {
        return alertJpaRepository.findAlertsFor(role, username);
    }

    @Override
    public int countAlerts(AlertType type, LocalDateTime periodStart, LocalDateTime periodEnd) {
        return alertJpaRepository.countByAlertTypeAndSentAtGreaterThanEqualAndSentAtLessThan(
                type, periodStart, periodEnd);
    }

    @Override
    public AlertRead saveRead(AlertRead read) {
        return alertReadJpaRepository.save(read);
    }

    @Override
    public List<AlertRead> findReadsByUsername(String username) {
        return alertReadJpaRepository.findByUsername(username);
    }

    @Override
    public ReminderLog saveReminderLog(ReminderLog reminderLog) {
        return reminderLogJpaRepository.save(reminderLog);
    }

    @Override
    public boolean wasRemindedSince(Long approvalRequestId, String approver, LocalDateTime since) {
        return reminderLogJpaRepository.existsByApprovalRequestIdAndApproverAndRemindedAtGreaterThanEqual(
                approvalRequestId, approver, since);
    }
}
