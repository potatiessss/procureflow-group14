package com.procureflow.notification;

import java.time.LocalDateTime;
import java.time.YearMonth;

// The monthly process report, with its PDF.
public record MonthlyProcessReport(
        YearMonth month,
        CycleTimeReport cycleTimes,
        int requestsCompleted,
        int requestsInProgress,
        int alertsSent,
        int remindersSent,
        byte[] pdf,
        LocalDateTime createdAt
) {
}
