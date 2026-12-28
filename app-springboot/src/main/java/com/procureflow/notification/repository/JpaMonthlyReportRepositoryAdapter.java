package com.procureflow.notification.repository;

import com.procureflow.notification.SavedMonthlyReport;
import com.procureflow.notification.impl.MonthlyReportRepository;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

// Bridges notification-component's plain MonthlyReportRepository to Spring Data JPA.
public class JpaMonthlyReportRepositoryAdapter implements MonthlyReportRepository {

    private final MonthlyReportJpaRepository monthlyReportJpaRepository;

    public JpaMonthlyReportRepositoryAdapter(MonthlyReportJpaRepository monthlyReportJpaRepository) {
        this.monthlyReportJpaRepository = monthlyReportJpaRepository;
    }

    @Override
    public SavedMonthlyReport save(SavedMonthlyReport report) {
        return monthlyReportJpaRepository.save(report);
    }

    @Override
    public Optional<SavedMonthlyReport> findByMonth(YearMonth month) {
        return monthlyReportJpaRepository.findById(month.toString());
    }

    @Override
    public List<SavedMonthlyReport> findAll() {
        return monthlyReportJpaRepository.findAllByOrderByReportMonthDesc();
    }
}
