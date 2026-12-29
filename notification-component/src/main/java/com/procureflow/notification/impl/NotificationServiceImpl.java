package com.procureflow.notification.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.UserNotification;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * Module 4's implementation of {@link NotificationService}. 
 * It holds no rules itself:
 * each call is passed to the class responsible for it. 
 * No Spring, no OSGi - storage, users, the PDF library and the clock are all passed in through the constructor.
 */
public class NotificationServiceImpl implements NotificationService {

    // Event type of the alert that tells managers and administrators a report is ready.
    public static final String REPORT_READY_EVENT = "MONTHLY_REPORT_READY";

    private final AlertRuleMatcher alertRuleMatcher;
    private final AlertDispatcher alertDispatcher;
    private final ReminderService reminderService;
    private final AuditTrailService auditTrailService;
    private final CycleTimeCalculator cycleTimeCalculator;
    private final MonthlyReportGenerator monthlyReportGenerator;

    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   AlertRuleRepository alertRuleRepository,
                                   AuditRepository auditRepository,
                                   MonthlyReportRepository monthlyReportRepository,
                                   UserRoleLookup userRoleLookup,
                                   ReportPdfExporter reportPdfExporter,
                                   Clock clock) {
        this.alertRuleMatcher = new AlertRuleMatcher(alertRuleRepository);
        this.alertDispatcher = new AlertDispatcher(notificationRepository, alertRuleMatcher, userRoleLookup, clock);
        this.reminderService = new ReminderService(notificationRepository, clock);
        this.auditTrailService = new AuditTrailService(auditRepository, clock);
        this.cycleTimeCalculator = new CycleTimeCalculator(auditRepository, new BottleneckDetector());
        this.monthlyReportGenerator = new MonthlyReportGenerator(
                cycleTimeCalculator, notificationRepository, monthlyReportRepository, reportPdfExporter, clock);
    }

    @Override
    public void sendAlert(String eventType, String recipientRole, String message) {
        alertDispatcher.sendAlert(eventType, recipientRole, message);
    }

    @Override
    public List<UserNotification> getNotifications(String username) {
        return alertDispatcher.getNotifications(username);
    }

    @Override
    public void markAsRead(Long alertId, String username) {
        alertDispatcher.markAsRead(alertId, username);
    }

    @Override
    public void saveAlertRule(String eventType, String recipientRole, String messageTemplate, boolean active) {
        alertRuleMatcher.saveAlertRule(eventType, recipientRole, messageTemplate, active);
    }

    @Override
    public void sendReminder(String approver, List<PendingTask> pendingTasks) {
        reminderService.sendReminder(approver, pendingTasks);
    }

    @Override
    public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
        auditTrailService.recordAudit(entityType, entityId, action, actor, detail);
    }

    @Override
    public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
        return auditTrailService.getAuditTrail(entityType, entityId);
    }

    @Override
    public CycleTimeReport getCycleTimeReport(LocalDate startDate, LocalDate endDate, String requestType) {
        return cycleTimeCalculator.calculateStageCycleTimes(startDate, endDate, requestType);
    }

    @Override
    public MonthlyProcessReport exportMonthlyReport(YearMonth month) {
        return monthlyReportGenerator.exportMonthlyReport(month);
    }
}
