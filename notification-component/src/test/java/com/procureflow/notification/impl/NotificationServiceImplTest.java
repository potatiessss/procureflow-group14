package com.procureflow.notification.impl;

import com.procureflow.notification.AlertStatus;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.StageCycleTime;
import com.procureflow.notification.UserNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationServiceImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 22, 10, 0);
    private static final LocalDate DECEMBER_1 = LocalDate.of(2026, 12, 1);
    private static final LocalDate DECEMBER_31 = LocalDate.of(2026, 12, 31);
    private static final Map<String, String> ROLE_BY_USERNAME = Map.of(
            "officer1", "EMPLOYEE", "officer2", "EMPLOYEE", "manager1", "MANAGER", "admin1", "ADMIN");

    private MutableClock clock;
    private InMemoryMonthlyReportRepository reportRepository;
    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(NOW);
        reportRepository = new InMemoryMonthlyReportRepository();
        service = new NotificationServiceImpl(
                new InMemoryNotificationRepository(),
                new InMemoryAlertRuleRepository(),
                new InMemoryAuditRepository(),
                reportRepository,
                username -> Optional.ofNullable(ROLE_BY_USERNAME.get(username)),
                report -> ("PDF " + report.month()).getBytes(),
                clock);
    }

    private void recordAuditAt(LocalDateTime time, String entityType, Long entityId, String action) {
        clock.set(time);
        service.recordAudit(entityType, entityId, action, "officer1", null);
        clock.set(NOW);
    }

    private PendingTask pendingTask(Long approvalRequestId, int hoursWaiting) {
        return new PendingTask(approvalRequestId, "VENDOR_ONBOARDING", 7L, NOW.minusHours(hoursWaiting));
    }

    // UC4.1 Send Notification

    @Test
    void sendAlert_noRule_reachesOnlyTheRoleGivenByTheModule() {
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "Vendor ABC was approved");

        List<UserNotification> officer = service.getNotifications("officer1");
        assertEquals(1, officer.size());
        assertEquals("Vendor ABC was approved", officer.get(0).message());
        assertEquals(AlertType.STAGE_ALERT, officer.get(0).alertType());
        assertEquals(AlertStatus.UNREAD, officer.get(0).status());
        assertEquals(NOW, officer.get(0).sentAt());
        assertTrue(service.getNotifications("manager1").isEmpty());
    }

    @Test
    void sendAlert_activeRule_addsTheRoleAndUsesTheTemplate() {
        service.saveAlertRule("VENDOR_SUSPENDED", "MANAGER", "{message}. Check its open purchase orders.", true);

        service.sendAlert("VENDOR_SUSPENDED", "EMPLOYEE", "Vendor ABC was suspended");

        assertEquals("Vendor ABC was suspended", service.getNotifications("officer1").get(0).message());
        assertEquals("Vendor ABC was suspended. Check its open purchase orders.",
                service.getNotifications("manager1").get(0).message());
    }

    @Test
    void sendAlert_inactiveRule_skipsThatRole() {
        service.saveAlertRule("VENDOR_APPROVED", "EMPLOYEE", "{message}", false);

        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "Vendor ABC was approved");

        assertTrue(service.getNotifications("officer1").isEmpty());
    }

    @Test
    void saveAlertRule_sameEventAndRole_updatesTheExistingRule() {
        service.saveAlertRule("VENDOR_SUSPENDED", "MANAGER", "old text", true);
        service.saveAlertRule("VENDOR_SUSPENDED", "MANAGER", "new text", true);

        service.sendAlert("VENDOR_SUSPENDED", "EMPLOYEE", "Vendor ABC was suspended");

        assertEquals(1, service.getNotifications("manager1").size());
        assertEquals("new text", service.getNotifications("manager1").get(0).message());
    }

    @Test
    void sendAlert_invalidInput_throwsAndSavesNothing() {
        assertThrows(IllegalArgumentException.class, () -> service.sendAlert(" ", "EMPLOYEE", "text"));
        assertThrows(IllegalArgumentException.class, () -> service.sendAlert("VENDOR_APPROVED", "GUEST", "text"));
        assertThrows(IllegalArgumentException.class, () -> service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", " "));

        assertTrue(service.getNotifications("officer1").isEmpty());
    }

    @Test
    void saveAlertRule_invalidInput_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.saveAlertRule("vendor approved", "MANAGER", "{message}", true));
        assertThrows(IllegalArgumentException.class,
                () -> service.saveAlertRule("VENDOR_APPROVED", "GUEST", "{message}", true));
        assertThrows(IllegalArgumentException.class,
                () -> service.saveAlertRule("VENDOR_APPROVED", "MANAGER", " ", true));
    }

    @Test
    void getNotifications_returnsNewestFirst() {
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "first");
        clock.set(NOW.plusMinutes(1));
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "second");

        assertEquals(List.of("second", "first"),
                service.getNotifications("officer1").stream().map(UserNotification::message).toList());
    }

    @Test
    void markAsRead_changesTheStatusForThatUserOnly() {
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "Vendor ABC was approved");
        Long alertId = service.getNotifications("officer1").get(0).alertId();

        service.markAsRead(alertId, "officer1");
        clock.set(NOW.plusHours(1));
        service.markAsRead(alertId, "officer1");

        UserNotification read = service.getNotifications("officer1").get(0);
        assertEquals(AlertStatus.READ, read.status());
        assertEquals(NOW, read.readAt());
        assertEquals(AlertStatus.UNREAD, service.getNotifications("officer2").get(0).status());
        assertNull(service.getNotifications("officer2").get(0).readAt());
    }

    @Test
    void markAsRead_alertOfAnotherRole_throwsNoSuchElement() {
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "Vendor ABC was approved");
        Long alertId = service.getNotifications("officer1").get(0).alertId();

        assertThrows(NoSuchElementException.class, () -> service.markAsRead(alertId, "manager1"));
    }

    // UC4.2 Send Pending Task Reminders

    @Test
    void sendReminder_severalTasks_createsOneReminderForTheApproverOnly() {
        service.sendReminder("manager1", List.of(pendingTask(1L, 26), pendingTask(2L, 48)));

        List<UserNotification> reminders = service.getNotifications("manager1");
        assertEquals(1, reminders.size());
        assertEquals(AlertType.REMINDER, reminders.get(0).alertType());
        assertTrue(reminders.get(0).message().contains("waiting 26 hours"));
        assertTrue(reminders.get(0).message().contains("waiting 48 hours"));
        assertTrue(service.getNotifications("admin1").isEmpty());
        assertTrue(service.getNotifications("unknownUser").isEmpty());
    }

    @Test
    void sendReminder_sameDay_remindsOnlyNewTasksAndRepeatsTheNextDay() {
        service.sendReminder("manager1", List.of(pendingTask(1L, 26)));
        service.sendReminder("manager1", List.of(pendingTask(1L, 26)));
        assertEquals(1, service.getNotifications("manager1").size());

        service.sendReminder("manager1", List.of(pendingTask(1L, 26), pendingTask(2L, 30)));
        assertEquals(2, service.getNotifications("manager1").size());

        clock.set(NOW.plusDays(1));
        service.sendReminder("manager1", List.of(pendingTask(1L, 26)));
        assertEquals(3, service.getNotifications("manager1").size());
    }

    @Test
    void sendReminder_emptyListSavesNothingAndMissingApproverThrows() {
        service.sendReminder("manager1", List.of());

        assertTrue(service.getNotifications("manager1").isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.sendReminder(" ", List.of(pendingTask(1L, 26))));
        assertThrows(IllegalArgumentException.class, () -> service.sendReminder("manager1", null));
    }

    // UC4.3 Record Audit Trail and UC4.4 View Audit Trail

    @Test
    void recordAudit_validEntry_isReturnedInTimeOrderForThatRecordOnly() {
        recordAuditAt(NOW, "VENDOR", 1L, "APPROVED");
        recordAuditAt(NOW.minusHours(5), "VENDOR", 1L, "REGISTERED");
        recordAuditAt(NOW, "VENDOR", 2L, "REGISTERED");
        recordAuditAt(NOW, "INVOICE", 1L, "CAPTURED");

        List<AuditEntry> trail = service.getAuditTrail("VENDOR", 1L);

        assertEquals(List.of("REGISTERED", "APPROVED"), trail.stream().map(AuditEntry::action).toList());
        assertEquals("officer1", trail.get(0).actor());
        assertEquals(NOW.minusHours(5), trail.get(0).timestamp());
        assertTrue(service.getAuditTrail("VENDOR", 99L).isEmpty());
    }

    @Test
    void recordAudit_missingValue_throwsAndSavesNothing() {
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit(" ", 1L, "APPROVED", "a", null));
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit("VENDOR", null, "APPROVED", "a", null));
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit("VENDOR", 1L, " ", "a", null));
        assertThrows(IllegalArgumentException.class, () -> service.recordAudit("VENDOR", 1L, "APPROVED", null, null));

        assertTrue(service.getAuditTrail("VENDOR", 1L).isEmpty());
    }

    // UC4.5 View Cycle-Time and Bottleneck Dashboard

    @Test
    void getCycleTimeReport_calculatesStageTimesAndFindsTheBottleneck() {
        LocalDateTime firstStepAt = LocalDateTime.of(2026, 12, 5, 8, 0);
        recordAuditAt(firstStepAt, "VENDOR", 1L, "REGISTERED");
        recordAuditAt(firstStepAt.plusHours(2), "VENDOR", 1L, "APPROVED");
        recordAuditAt(firstStepAt, "VENDOR", 2L, "REGISTERED");
        recordAuditAt(firstStepAt.plusHours(6), "VENDOR", 2L, "APPROVED");
        recordAuditAt(firstStepAt, "INVOICE", 1L, "CAPTURED");
        recordAuditAt(firstStepAt.plusHours(10), "INVOICE", 1L, "MATCHED");

        CycleTimeReport report = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31);

        StageCycleTime vendorStage = report.stages().stream()
                .filter(stage -> stage.stageName().equals("VENDOR: REGISTERED to APPROVED"))
                .findFirst().orElseThrow();
        assertEquals(2, vendorStage.requestCount());
        assertEquals(4.0, vendorStage.averageHours());
        assertEquals(2.0, vendorStage.minHours());
        assertEquals(6.0, vendorStage.maxHours());

        assertEquals("INVOICE: CAPTURED to MATCHED", report.bottleneckStage());
        assertEquals(10.0, report.longestWaitingRequests().get(0).waitingHours());
        assertEquals(1L, report.longestWaitingRequests().get(0).entityId());
        assertEquals(2, report.requestsCompleted());
        assertEquals(1, report.requestsInProgress());
        assertEquals(4.0, report.averageEndToEndHours());
        assertFalse(report.noActivity());
    }

    @Test
    void getCycleTimeReport_ignoresWhatHappensAfterARequestIsFinished() {
        LocalDateTime firstStepAt = LocalDateTime.of(2026, 12, 5, 8, 0);
        recordAuditAt(firstStepAt, "VENDOR", 1L, "REGISTERED");
        recordAuditAt(firstStepAt.plusHours(2), "VENDOR", 1L, "APPROVED");
        recordAuditAt(firstStepAt.plusDays(10), "VENDOR", 1L, "SUSPENDED");

        CycleTimeReport report = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31);

        assertEquals(1, report.stages().size());
        assertEquals("VENDOR: REGISTERED to APPROVED", report.bottleneckStage());
        assertEquals(1, report.requestsCompleted());
        assertEquals(0, report.requestsInProgress());
    }

    @Test
    void getCycleTimeReport_paidAndRejectedInvoices_countAsCompleted() {
        LocalDateTime firstStepAt = LocalDateTime.of(2026, 12, 5, 8, 0);
        recordAuditAt(firstStepAt, "INVOICE", 1L, "MISMATCH_RESOLVED");
        recordAuditAt(firstStepAt.plusHours(4), "INVOICE", 1L, "PAYMENT_RECORDED");
        recordAuditAt(firstStepAt, "INVOICE", 2L, "MISMATCH_REJECTED");

        CycleTimeReport report = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31, "INVOICE");

        assertEquals(2, report.requestsCompleted());
        assertEquals(0, report.requestsInProgress());
        assertEquals("INVOICE: MISMATCH_RESOLVED to PAYMENT_RECORDED", report.bottleneckStage());
    }

    @Test
    void getCycleTimeReport_approvalRulesAndDelegations_areNotCountedAsRequests() {
        LocalDateTime firstStepAt = LocalDateTime.of(2026, 12, 5, 8, 0);
        recordAuditAt(firstStepAt, "VENDOR", 1L, "REGISTERED");
        recordAuditAt(firstStepAt.plusHours(2), "VENDOR", 1L, "APPROVED");
        recordAuditAt(firstStepAt, "APPROVAL_RULE", 1L, "CREATED");
        recordAuditAt(firstStepAt.plusHours(9), "APPROVAL_RULE", 1L, "UPDATED");
        recordAuditAt(firstStepAt, "DELEGATION", 1L, "CREATED");

        CycleTimeReport report = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31);

        assertEquals(1, report.stages().size());
        assertEquals("VENDOR: REGISTERED to APPROVED", report.bottleneckStage());
        assertEquals(1, report.requestsCompleted());
        assertEquals(0, report.requestsInProgress());
    }

    @Test
    void getCycleTimeReport_createdPurchaseOrder_countsAsCompleted() {
        recordAuditAt(LocalDateTime.of(2026, 12, 5, 8, 0), "PURCHASE_ORDER", 1L, "PURCHASE_ORDER_CREATED");

        CycleTimeReport report = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31, "PURCHASE_ORDER");

        assertFalse(report.noActivity());
        assertEquals(1, report.requestsCompleted());
        assertEquals(0, report.requestsInProgress());
    }

    @Test
    void getCycleTimeReport_requestTypeGiven_usesOnlyThatType() {
        LocalDateTime firstStepAt = LocalDateTime.of(2026, 12, 5, 8, 0);
        recordAuditAt(firstStepAt, "VENDOR", 1L, "REGISTERED");
        recordAuditAt(firstStepAt.plusHours(2), "VENDOR", 1L, "APPROVED");
        recordAuditAt(firstStepAt, "INVOICE", 1L, "CAPTURED");
        recordAuditAt(firstStepAt.plusHours(10), "INVOICE", 1L, "MATCHED");

        CycleTimeReport vendorReport = service.getCycleTimeReport(DECEMBER_1, DECEMBER_31, "VENDOR");

        assertEquals(1, vendorReport.stages().size());
        assertEquals("VENDOR: REGISTERED to APPROVED", vendorReport.bottleneckStage());
        assertEquals(0, vendorReport.requestsInProgress());
        assertTrue(service.getCycleTimeReport(DECEMBER_1, DECEMBER_31, "PAYMENT").noActivity());
    }

    @Test
    void getCycleTimeReport_noDataInRange_reportsNoActivity() {
        recordAuditAt(LocalDateTime.of(2026, 12, 5, 8, 0), "VENDOR", 1L, "REGISTERED");

        CycleTimeReport report = service.getCycleTimeReport(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

        assertTrue(report.noActivity());
        assertTrue(report.stages().isEmpty());
        assertNull(report.bottleneckStage());
    }

    @Test
    void getCycleTimeReport_endBeforeStart_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> service.getCycleTimeReport(DECEMBER_31, DECEMBER_1));
    }

    // UC4.6 Export Monthly Process Report

    @Test
    void exportMonthlyReport_finishedMonth_countsOnlyThatMonthAndSavesThePdf() {
        LocalDateTime november = LocalDateTime.of(2026, 11, 10, 9, 0);
        recordAuditAt(november, "VENDOR", 1L, "REGISTERED");
        recordAuditAt(november.plusHours(3), "VENDOR", 1L, "APPROVED");
        recordAuditAt(november, "VENDOR", 2L, "REGISTERED");
        clock.set(november);
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "Vendor ABC was approved");
        service.sendReminder("manager1", List.of(pendingTask(1L, 26)));
        clock.set(NOW);
        service.sendAlert("VENDOR_APPROVED", "EMPLOYEE", "A December alert");

        MonthlyProcessReport report = service.exportMonthlyReport(YearMonth.of(2026, 11));

        assertEquals(1, report.requestsCompleted());
        assertEquals(1, report.requestsInProgress());
        assertEquals(1, report.alertsSent());
        assertEquals(1, report.remindersSent());
        assertNotNull(report.pdf());
        assertArrayEquals(report.pdf(), reportRepository.findByMonth(YearMonth.of(2026, 11)).orElseThrow().getPdf());
    }

    @Test
    void exportMonthlyReport_exportedTwice_replacesTheSavedReport() {
        service.exportMonthlyReport(YearMonth.of(2026, 11));
        clock.set(NOW.plusHours(1));
        service.exportMonthlyReport(YearMonth.of(2026, 11));

        assertEquals(1, reportRepository.findAll().size());
        assertEquals(NOW.plusHours(1), reportRepository.findAll().get(0).getCreatedAt());
    }

    @Test
    void exportMonthlyReport_noActivity_isStillCreated() {
        MonthlyProcessReport report = service.exportMonthlyReport(YearMonth.of(2026, 11));

        assertTrue(report.cycleTimes().noActivity());
        assertNotNull(report.pdf());
    }

    @Test
    void exportMonthlyReport_currentOrFutureMonth_throwsAndSavesNothing() {
        assertThrows(IllegalArgumentException.class, () -> service.exportMonthlyReport(YearMonth.of(2026, 12)));
        assertThrows(IllegalArgumentException.class, () -> service.exportMonthlyReport(YearMonth.of(2027, 1)));

        assertTrue(reportRepository.findAll().isEmpty());
    }
}
