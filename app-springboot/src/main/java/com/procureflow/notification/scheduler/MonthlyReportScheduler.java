package com.procureflow.notification.scheduler;

import com.procureflow.notification.NotificationService;
import com.procureflow.notification.impl.NotificationServiceImpl;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * Creates last month's process report on the first day of every month at 12:30 a.m.
 * Set {@code app.monthly-report.enabled=false} to switch the schedule off.
 */
@Component
@ConditionalOnProperty(name = "app.monthly-report.enabled", havingValue = "true", matchIfMissing = true)
public class MonthlyReportScheduler {

    private final NotificationService notificationService;

    public MonthlyReportScheduler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Exports the previous month, then tells managers and administrators that the report is ready.
    @Scheduled(cron = "0 30 0 1 * *")
    public void exportPreviousMonth() {
        YearMonth previousMonth = YearMonth.now().minusMonths(1);
        notificationService.exportMonthlyReport(previousMonth);

        String message = "The process report for " + previousMonth + " is ready";
        notificationService.sendAlert(NotificationServiceImpl.REPORT_READY_EVENT, "MANAGER", message);
        notificationService.sendAlert(NotificationServiceImpl.REPORT_READY_EVENT, "ADMIN", message);
    }
}
