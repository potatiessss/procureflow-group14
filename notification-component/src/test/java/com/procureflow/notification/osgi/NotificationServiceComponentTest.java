package com.procureflow.notification.osgi;

import com.procureflow.notification.AlertStatus;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.PendingTask;
import com.procureflow.notification.UserNotification;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Checks that the OSGi component passes every operation to the real service.
class NotificationServiceComponentTest {

    private NotificationServiceComponent component;

    @BeforeEach
    void setUp() {
        component = new NotificationServiceComponent();
        component.activate();
    }

    @Test
    void alertsAndRules_reachTheDemoUsersOfEachRole() {
        component.saveAlertRule("VENDOR_SUSPENDED", "MANAGER", "Check: {message}", true);
        component.sendAlert("VENDOR_SUSPENDED", "EMPLOYEE", "Vendor ABC was suspended");

        UserNotification officerAlert = component.getNotifications("officer1").get(0);
        component.markAsRead(officerAlert.alertId(), "officer1");

        assertEquals(AlertStatus.READ, component.getNotifications("officer1").get(0).status());
        assertEquals(AlertStatus.UNREAD, component.getNotifications("officer2").get(0).status());
        assertEquals("Check: Vendor ABC was suspended", component.getNotifications("manager1").get(0).message());
    }

    @Test
    void sendReminder_reachesTheApprover() {
        component.sendReminder("manager1", List.of(
                new PendingTask(1L, "VENDOR_ONBOARDING", 7L, LocalDateTime.now().minusHours(26))));

        assertEquals(AlertType.REMINDER, component.getNotifications("manager1").get(0).alertType());
    }

    @Test
    void auditEntries_feedTheAuditTrailAndTheReports() {
        component.recordAudit("VENDOR", 1L, "REGISTERED", "officer1", null);
        component.recordAudit("VENDOR", 1L, "APPROVED", "manager1", null);

        LocalDate today = LocalDate.now();
        assertEquals(2, component.getAuditTrail("VENDOR", 1L).size());
        assertFalse(component.getCycleTimeReport(today.minusDays(1), today).noActivity());
        assertTrue(component.exportMonthlyReport(YearMonth.now().minusMonths(2)).cycleTimes().noActivity());
    }
}
