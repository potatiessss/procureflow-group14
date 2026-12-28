package com.procureflow.notification.impl;

import com.procureflow.notification.SavedMonthlyReport;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

// Stores the monthly reports that have been exported.
public interface MonthlyReportRepository {

    // Saves the report, replacing an earlier one for the same month.
    SavedMonthlyReport save(SavedMonthlyReport report);

    // The saved report of one month, or empty if it was never exported.
    Optional<SavedMonthlyReport> findByMonth(YearMonth month);

    // All saved reports, newest month first.
    List<SavedMonthlyReport> findAll();
}
