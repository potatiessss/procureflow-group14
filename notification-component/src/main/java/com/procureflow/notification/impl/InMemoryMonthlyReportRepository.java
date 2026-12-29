package com.procureflow.notification.impl;

import com.procureflow.notification.SavedMonthlyReport;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// Keeps the saved monthly reports in memory. Used by the unit tests.
public class InMemoryMonthlyReportRepository implements MonthlyReportRepository {

    private final Map<String, SavedMonthlyReport> reportsByMonth = new ConcurrentHashMap<>();

    @Override
    public SavedMonthlyReport save(SavedMonthlyReport report) {
        reportsByMonth.put(report.getReportMonth(), report);
        return report;
    }

    @Override
    public Optional<SavedMonthlyReport> findByMonth(YearMonth month) {
        return Optional.ofNullable(reportsByMonth.get(month.toString()));
    }

    @Override
    public List<SavedMonthlyReport> findAll() {
        return reportsByMonth.values().stream()
                .sorted(Comparator.comparing(SavedMonthlyReport::getReportMonth).reversed())
                .toList();
    }
}
