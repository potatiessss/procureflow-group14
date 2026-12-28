package com.procureflow.notification.impl;

import com.procureflow.notification.AlertType;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.MonthlyProcessReport;
import com.procureflow.notification.SavedMonthlyReport;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;

// Builds and saves the monthly process report.
class MonthlyReportGenerator {

    private final CycleTimeCalculator cycleTimeCalculator;
    private final NotificationRepository notificationRepository;
    private final MonthlyReportRepository monthlyReportRepository;
    private final ReportPdfExporter reportPdfExporter;
    private final Clock clock;

    MonthlyReportGenerator(CycleTimeCalculator cycleTimeCalculator,
                           NotificationRepository notificationRepository,
                           MonthlyReportRepository monthlyReportRepository,
                           ReportPdfExporter reportPdfExporter,
                           Clock clock) {
        this.cycleTimeCalculator = cycleTimeCalculator;
        this.notificationRepository = notificationRepository;
        this.monthlyReportRepository = monthlyReportRepository;
        this.reportPdfExporter = reportPdfExporter;
        this.clock = clock;
    }

    // Collects the figures of a finished month, creates the PDF, saves it and returns the report.
    MonthlyProcessReport exportMonthlyReport(YearMonth month) {
        if (month == null) {
            throw new IllegalArgumentException("Month is required");
        }
        if (!month.isBefore(YearMonth.now(clock))) {
            throw new IllegalArgumentException("The month has not finished yet: " + month);
        }

        LocalDateTime monthStart = month.atDay(1).atStartOfDay();
        LocalDateTime nextMonthStart = month.plusMonths(1).atDay(1).atStartOfDay();
        CycleTimeReport cycleTimes = cycleTimeCalculator.calculateStageCycleTimes(
                month.atDay(1), month.atEndOfMonth(), null);
        int alertsSent = notificationRepository.countAlerts(AlertType.STAGE_ALERT, monthStart, nextMonthStart);
        int remindersSent = notificationRepository.countAlerts(AlertType.REMINDER, monthStart, nextMonthStart);
        LocalDateTime createdAt = LocalDateTime.now(clock);

        // The PDF is made from the report's own figures, so it is added in a second step.
        byte[] pdf = reportPdfExporter.export(
                buildReport(month, cycleTimes, alertsSent, remindersSent, null, createdAt));
        monthlyReportRepository.save(SavedMonthlyReport.builder()
                .reportMonth(month.toString())
                .pdf(pdf)
                .createdAt(createdAt)
                .build());
        return buildReport(month, cycleTimes, alertsSent, remindersSent, pdf, createdAt);
    }

    // Puts the figures of the month into one report object.
    private MonthlyProcessReport buildReport(YearMonth month, CycleTimeReport cycleTimes, int alertsSent,
                                             int remindersSent, byte[] pdf, LocalDateTime createdAt) {
        return new MonthlyProcessReport(month, cycleTimes, cycleTimes.requestsCompleted(),
                cycleTimes.requestsInProgress(), alertsSent, remindersSent, pdf, createdAt);
    }
}
