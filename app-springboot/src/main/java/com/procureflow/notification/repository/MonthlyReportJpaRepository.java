package com.procureflow.notification.repository;

import com.procureflow.notification.SavedMonthlyReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Reads and saves rows of the monthly_reports table. The key is the month, for example 2026-11.
@Repository
public interface MonthlyReportJpaRepository extends JpaRepository<SavedMonthlyReport, String> {

    // All saved reports, newest month first.
    List<SavedMonthlyReport> findAllByOrderByReportMonthDesc();
}
