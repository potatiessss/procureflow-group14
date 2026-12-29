package com.procureflow.vendor;

public record VendorPerformanceEntry(
        Long vendorId,
        String vendorName,
        double averageRating,
        int ratedOrderCount,
        int deliveryCount,
        double onTimeDeliveryRate,
        int mismatchCount
) {
}
