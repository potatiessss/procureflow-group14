package com.procureflow.vendor;

import java.time.LocalDate;
import java.util.List;

/**
 * Module 1 (Vendor Management) business contract. Implemented once in
 * vendor-component and wired by both app-springboot and app-osgi.
 *
 * Vendor must not depend on PurchasingService or InvoiceService - Modules 2
 * and 3 push delivery and invoice-mismatch data in through recordDelivery/
 * recordInvoiceMismatch instead, so there is no dependency cycle.
 */
public interface VendorService {

    VendorResponse registerVendor(VendorRequest request, List<VendorDocument> documents, String officer);

    VendorResponse approveVendor(Long id, String manager);

    VendorResponse rejectVendor(Long id, String manager, String reason);

    VendorRating rateVendor(Long vendorId, Long purchaseOrderId, int score, String comment, String officer);

    VendorResponse suspendVendor(Long id, String admin, String reason, LocalDate endDate);

    VendorResponse blacklistVendor(Long id, String admin, String reason);

    VendorResponse reactivateVendor(Long id, String actor);

    // Reactivates every SUSPENDED vendor whose suspendedUntil has passed; called by each app's scheduler.
    void reactivateExpiredSuspensions(LocalDate today);

    // Null vendorIdOrNull means all vendors.
    VendorPerformanceReport getPerformanceReport(Long vendorIdOrNull, LocalDate from, LocalDate to);

    VendorResponse getVendor(Long id);

    List<VendorResponse> listVendors();

    // Used by Module 2 to pick vendors for quotations.
    List<VendorResponse> listApprovedVendors();

    // True only when the status is APPROVED.
    boolean isVendorActive(Long id);

    // Called by Module 2 when goods are received.
    void recordDelivery(Long vendorId, Long purchaseOrderId, LocalDate expectedDate, LocalDate receivedDate);

    // Called by Module 3 when a 3-way match fails.
    void recordInvoiceMismatch(Long vendorId, Long invoiceId, String reason);
}
