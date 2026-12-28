package com.procureflow.notification.osgi;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.UserNotification;
import com.procureflow.notification.impl.InMemoryAlertRuleRepository;
import com.procureflow.notification.impl.InMemoryAuditRepository;
import com.procureflow.notification.impl.InMemoryMonthlyReportRepository;
import com.procureflow.notification.impl.InMemoryNotificationRepository;
import com.procureflow.notification.impl.NotificationServiceImpl;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Publishes Module 4 as a NotificationService in the OSGi service registry.
 * Every call is passed to the same NotificationServiceImpl that Spring Boot uses.
 * It has no @Reference because Module 4 does not need any other module.
 *
 * immediate = true keeps this component running even when no other bundle is using it.
 * Otherwise OSGi could stop it between two shell commands and the in-memory data would be lost.
 */
@Component(service = NotificationService.class, immediate = true)
public class NotificationServiceComponent implements NotificationService {

    // The OSGi version has no login or users table, so these demo users are used instead.
    private static final Map<String, String> ROLE_BY_DEMO_USERNAME = Map.of(
            "officer1", "EMPLOYEE",
            "officer2", "EMPLOYEE",
            "manager1", "MANAGER",
            "admin1", "ADMIN");

    private NotificationServiceImpl delegate;

    // Runs when the bundle starts. Creates the service with in-memory storage.
    @Activate
    protected void activate() {
        this.delegate = new NotificationServiceImpl(
                new InMemoryNotificationRepository(),
                new InMemoryAlertRuleRepository(),
                new InMemoryAuditRepository(),
                new InMemoryMonthlyReportRepository(),
                username -> Optional.ofNullable(ROLE_BY_DEMO_USERNAME.get(username)),
                // No PDF library is installed in Felix, so the report is printed in the shell instead.
                report -> new byte[0],
                Clock.systemDefaultZone());
    }

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        delegate.sendAlert(eventType, recipientRole, message);
    }

    @Override
    public void sendReminder(String approver, List<PendingTask> pendingTasks) {
        delegate.sendReminder(approver, pendingTasks);
    }

    @Override
    public List<UserNotification> getNotifications(String username) {
        return delegate.getNotifications(username);
    }

    @Override
    public void markAsRead(Long alertId, String username) {
        delegate.markAsRead(alertId, username);
    }

    @Override
    public void saveAlertRule(String eventType, String recipientRole, String messageTemplate, boolean active) {
        delegate.saveAlertRule(eventType, recipientRole, messageTemplate, active);
    }

    @Override
    public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        delegate.recordAudit(entityType, entityId, action, actor, detail);
    }

    @Override
    public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        return delegate.getAuditTrail(entityType, entityId);
    }

    @Override
    public CycleTimeReport getCycleTimeReport(LocalDate startDate, LocalDate endDate, String requestType) {
        return delegate.getCycleTimeReport(startDate, endDate, requestType);
    }

    @Override
    public MonthlyProcessReport exportMonthlyReport(YearMonth month) {
        return delegate.exportMonthlyReport(month);
    }
}
