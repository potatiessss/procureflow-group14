package com.procureflow.notification.dto;

import java.time.LocalDateTime;
import java.time.YearMonth;

// One line in the list of saved monthly reports.
public record MonthlyReportSummary(
        YearMonth month,
        LocalDateTime createdAt
) {
}
