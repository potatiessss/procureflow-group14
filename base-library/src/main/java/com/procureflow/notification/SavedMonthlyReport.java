package com.procureflow.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * The PDF of a monthly process report that has been exported. 
 * The month is the primary key,
 * exporting the same month again replaces the earlier report.
 */
@Entity
@Table(name = "monthly_reports")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedMonthlyReport {

    private static final int MAX_PDF_BYTES = 1_000_000;

    // The reported month as text, for example 2026-11.
    @Id
    @Column(length = 7)
    private String reportMonth;

    @Column(nullable = false, length = MAX_PDF_BYTES)
    private byte[] pdf;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
