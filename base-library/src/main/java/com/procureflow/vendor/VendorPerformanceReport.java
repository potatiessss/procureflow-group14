package com.procureflow.vendor;

public record VendorPerformanceReport(
        Long vendorId,
        String vendorName,
        VendorStatus status,
        double averageRating,
        int ratingCount
) {
}
