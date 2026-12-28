package com.procureflow.notification.osgi;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.StageCycleTime;
import com.procureflow.notification.UserNotification;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Gogo shell commands for Module 4, for example notification:audit VENDOR 1.
 * Gogo finds them through the two osgi.command properties:
 * the scope is the word before the colon and each function is a method of this class.
 */
@Component(service = NotificationCommands.class, property = {
        "osgi.command.scope=notification",
        "osgi.command.function=alert",
        "osgi.command.function=rule",
        "osgi.command.function=list",
        "osgi.command.function=read",
        "osgi.command.function=remind",
        "osgi.command.function=record",
        "osgi.command.function=audit",
        "osgi.command.function=dashboard",
        "osgi.command.function=report"
})
public class NotificationCommands {

    private static final int DASHBOARD_DAYS = 30;
    private static final int MINUTES_PER_HOUR = 60;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // OSGi finds the service in the service registry and sets this field.
    @Reference
    private NotificationService notificationService;

    // notification:alert <eventType> <recipientRole> <message>
    public void alert(String eventType, String recipientRole, String... message) {
        notificationService.sendAlert(eventType, recipientRole, joinWords(message));
        System.out.println("Alert " + eventType + " processed for " + recipientRole);
    }

    // notification:rule <eventType> <recipientRole> <true or false> <messageTemplate>
    public void rule(String eventType, String recipientRole, boolean active, String... messageTemplate) {
        notificationService.saveAlertRule(eventType, recipientRole, joinWords(messageTemplate), active);
        System.out.println("Rule saved: " + eventType + " for " + recipientRole
                + " is " + (active ? "ACTIVE" : "INACTIVE"));
    }

    // notification:list <username>
    public void list(String username) {
        List<UserNotification> notifications = notificationService.getNotifications(username);
        if (notifications.isEmpty()) {
            System.out.println("No notifications for " + username);
            return;
        }
        for (UserNotification notification : notifications) {
            System.out.printf("%d  %-6s  %-12s  %s  %s%n",
                    notification.alertId(), notification.status(), notification.alertType(),
                    notification.sentAt().format(TIME_FORMAT), notification.message());
        }
    }

    // notification:read <alertId> <username>
    public void read(long alertId, String username) {
        notificationService.markAsRead(alertId, username);
        System.out.println("Notification " + alertId + " is now READ for " + username);
    }

    // notification:remind <approver> <approvalRequestId> <hoursWaiting>
    public void remind(String approver, long approvalRequestId, int hoursWaiting) {
        // Module 5 normally sends the waiting tasks. One demo task is created here instead.
        PendingTask pendingTask = new PendingTask(approvalRequestId, "VENDOR_ONBOARDING", approvalRequestId,
                LocalDateTime.now().minusHours(hoursWaiting));
        notificationService.sendReminder(approver, List.of(pendingTask));
        System.out.println("Reminder processed for " + approver + " (each task is reminded once a day)");
    }

    // notification:record <entityType> <entityId> <action> <actor> <detail>
    public void record(String entityType, long entityId, String action, String actor, String... detail) {
        notificationService.recordAudit(entityType, entityId, action, actor, joinWords(detail));
        System.out.println("Audit entry saved: " + action + " on " + entityType + " " + entityId);
    }

    // notification:audit <entityType> <entityId>
    public void audit(String entityType, long entityId) {
        List<AuditEntry> auditTrail = notificationService.getAuditTrail(entityType, entityId);
        if (auditTrail.isEmpty()) {
            System.out.println("No history was found for this request");
            return;
        }
        for (AuditEntry entry : auditTrail) {
            System.out.printf("%s  %-12s  by %-10s  %s%n",
                    entry.timestamp().format(TIME_FORMAT), entry.action(), entry.actor(), entry.detail());
        }
    }

    // notification:dashboard, for the last 30 days
    public void dashboard() {
        LocalDate today = LocalDate.now();
        printCycleTimes(notificationService.getCycleTimeReport(today.minusDays(DASHBOARD_DAYS), today));
    }

    // notification:report <month>, for example notification:report 2026-11
    public void report(String month) {
        MonthlyProcessReport monthlyReport = notificationService.exportMonthlyReport(YearMonth.parse(month));
        System.out.println("Monthly Process Report " + monthlyReport.month());
        printCycleTimes(monthlyReport.cycleTimes());
        System.out.println("Alerts sent: " + monthlyReport.alertsSent());
        System.out.println("Reminders sent: " + monthlyReport.remindersSent());
    }

    // Prints the stage times and the bottleneck, used by both the dashboard and the monthly report.
    private void printCycleTimes(CycleTimeReport cycleTimes) {
        System.out.println("Period: " + cycleTimes.startDate() + " to " + cycleTimes.endDate());
        if (cycleTimes.noActivity()) {
            System.out.println("No activity in this period");
        }
        for (StageCycleTime stage : cycleTimes.stages()) {
            System.out.printf("%-35s requests=%d avg=%s min=%s max=%s%n",
                    stage.stageName(), stage.requestCount(), formatDuration(stage.averageHours()),
                    formatDuration(stage.minHours()), formatDuration(stage.maxHours()));
        }
        if (cycleTimes.bottleneckStage() != null) {
            System.out.println("Bottleneck stage: " + cycleTimes.bottleneckStage());
        }
        System.out.println("Requests completed: " + cycleTimes.requestsCompleted()
                + ", in progress: " + cycleTimes.requestsInProgress());
    }

    // Shows less than one hour in minutes, because a live demo only takes a few minutes.
    private String formatDuration(double hours) {
        return hours < 1
                ? String.format("%.1f min", hours * MINUTES_PER_HOUR)
                : String.format("%.1f h", hours);
    }

    // Gogo splits a sentence into separate words, so they are joined back together here.
    private String joinWords(String[] words) {
        return String.join(" ", words);
    }
}
