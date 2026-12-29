package com.procureflow.notification.service;

import com.procureflow.notification.SavedMonthlyReport;
import com.procureflow.notification.dto.MonthlyReportSummary;
import com.procureflow.notification.impl.MonthlyReportRepository;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.List;
import java.util.NoSuchElementException;

// Lists and returns the monthly reports that have already been exported.
@Service
public class MonthlyReportArchiveService {

    private final MonthlyReportRepository monthlyReportRepository;

    public MonthlyReportArchiveService(MonthlyReportRepository monthlyReportRepository) {
        this.monthlyReportRepository = monthlyReportRepository;
    }

    // Lists the saved reports without their PDFs, newest month first.
    public List<MonthlyReportSummary> listSavedReports() {
        return monthlyReportRepository.findAll().stream()
                .map(report -> new MonthlyReportSummary(
                        YearMonth.parse(report.getReportMonth()), report.getCreatedAt()))
                .toList();
    }

    // Returns the PDF of one month, or a "not found" error if it was never exported.
    public byte[] getSavedReportPdf(YearMonth month) {
        return monthlyReportRepository.findByMonth(month)
                .map(SavedMonthlyReport::getPdf)
                .orElseThrow(() -> new NoSuchElementException("No saved report for " + month));
    }
}
