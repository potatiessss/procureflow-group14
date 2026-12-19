package com.procureflow.vendor;

import java.time.LocalDate;
import java.util.List;

public record VendorPerformanceReport(
        LocalDate from,
        LocalDate to,
        boolean noActivity,
        List<VendorPerformanceEntry> entries
) {
}
