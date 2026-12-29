package com.procureflow.vendor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Read-only view of a Vendor handed back to callers instead of the JPA entity itself. */
public record VendorResponse(
        Long id,
        String name,
        String registrationNumber,
        String email,
        String phone,
        String address,
        VendorStatus status,
        double rating,
        int ratingCount,
        Long approvalRequestId,
        LocalDate suspendedUntil,
        LocalDateTime createdAt
) {

    public static VendorResponse from(Vendor vendor) {
        return new VendorResponse(
                vendor.getId(),
                vendor.getName(),
                vendor.getRegistrationNumber(),
                vendor.getEmail(),
                vendor.getPhone(),
                vendor.getAddress(),
                vendor.getStatus(),
                vendor.getRating(),
                vendor.getRatingCount(),
                vendor.getApprovalRequestId(),
                vendor.getSuspendedUntil(),
                vendor.getCreatedAt()
        );
    }
}
