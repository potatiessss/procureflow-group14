package com.procureflow.vendor;

import java.util.List;

/**
 * Module 1 (Vendor Management) business contract. Implemented once in
 * vendor-component and wired by both app-springboot and app-osgi.
 */
public interface VendorService {

    Vendor registerVendor(VendorRequest request);

    Vendor approveVendor(Long id);

    Vendor rejectVendor(Long id, String reason);

    Vendor rateVendor(Long id, int score);

    Vendor suspendVendor(Long id, String reason);

    Vendor reinstateVendor(Long id);

    Vendor blacklistVendor(Long id, String reason);

    Vendor getVendor(Long id);

    List<Vendor> listVendors();

    VendorPerformanceReport getPerformanceReport(Long id);
}
