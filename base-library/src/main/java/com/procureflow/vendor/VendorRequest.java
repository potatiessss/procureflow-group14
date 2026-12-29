package com.procureflow.vendor;

public record VendorRequest(
        String name,
        String registrationNumber,
        String email,
        String phone,
        String address
) {
}
