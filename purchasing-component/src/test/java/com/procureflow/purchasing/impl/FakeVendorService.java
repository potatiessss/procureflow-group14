package com.procureflow.purchasing.impl;

import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Test-only implementation of Module 1's interface for purchasing unit tests. */
public class FakeVendorService implements VendorService {

    private final Map<Long, VendorResponse> vendors = new LinkedHashMap<>();
    private final List<Delivery> deliveries = new ArrayList<>();

    public FakeVendorService() {
        setVendorStatus(1L, VendorStatus.APPROVED);
        setVendorStatus(2L, VendorStatus.APPROVED);
        setVendorStatus(3L, VendorStatus.APPROVED);
    }

    // Tests can suspend a vendor after quoting, before a purchase order is issued.
    public void setVendorStatus(Long id, VendorStatus status) {
        Objects.requireNonNull(id, "Vendor ID is required");
        Objects.requireNonNull(status, "Vendor status is required");
        vendors.put(id, response(id, status));
    }

    private VendorResponse response(Long id, VendorStatus status) {
        return new VendorResponse(
                id, "Test Vendor " + id, "TEST-" + id,
                "vendor" + id + "@example.com", null, null,
                status, 0.0, 0, null, null, null);
    }

    @Override
    public VendorResponse getVendor(Long id) {
        Objects.requireNonNull(id, "Vendor ID is required");
        VendorResponse vendor = vendors.get(id);
        // Preserve the original test rule for IDs outside the approved set.
        return vendor != null ? vendor : response(id, VendorStatus.SUSPENDED);
    }

    @Override
    public List<VendorResponse> listVendors() {
        return List.copyOf(vendors.values());
    }

    @Override
    public List<VendorResponse> listApprovedVendors() {
        return vendors.values().stream()
                .filter(vendor -> vendor.status() == VendorStatus.APPROVED)
                .toList();
    }

    @Override
    public boolean isVendorActive(Long id) {
        VendorResponse vendor = vendors.get(id);
        return vendor != null && vendor.status() == VendorStatus.APPROVED;
    }

    public record Delivery(Long vendorId, Long purchaseOrderId,
                           LocalDate expectedDate, LocalDate receivedDate) {}

    @Override
    public void recordDelivery(Long vendorId, Long purchaseOrderId,
                               LocalDate expectedDate, LocalDate receivedDate) {
        Objects.requireNonNull(vendorId, "Vendor ID is required");
        deliveries.add(new Delivery(vendorId, purchaseOrderId, expectedDate, receivedDate));
    }

    public List<Delivery> getDeliveries() {
        return List.copyOf(deliveries);
    }

    // Fail visibly if purchasing starts using a method the tests do not model.
    private UnsupportedOperationException unsupported(String method) {
        return new UnsupportedOperationException("Unexpected VendorService call: " + method);
    }

    @Override
    public VendorResponse registerVendor(VendorRequest request,
                                         List<VendorDocument> documents, String officer) {
        throw unsupported("registerVendor");
    }

    @Override
    public VendorResponse approveVendor(Long id, String manager) {
        throw unsupported("approveVendor");
    }

    @Override
    public VendorResponse rejectVendor(Long id, String manager, String reason) {
        throw unsupported("rejectVendor");
    }

    @Override
    public VendorRating rateVendor(Long vendorId, Long purchaseOrderId,
                                   int score, String comment, String officer) {
        throw unsupported("rateVendor");
    }

    @Override
    public VendorResponse suspendVendor(Long id, String admin,
                                        String reason, LocalDate endDate) {
        throw unsupported("suspendVendor");
    }

    @Override
    public VendorResponse blacklistVendor(Long id, String admin, String reason) {
        throw unsupported("blacklistVendor");
    }

    @Override
    public VendorResponse reactivateVendor(Long id, String actor) {
        throw unsupported("reactivateVendor");
    }

    @Override
    public void reactivateExpiredSuspensions(LocalDate today) {
        throw unsupported("reactivateExpiredSuspensions");
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long vendorIdOrNull,
                                                       LocalDate from, LocalDate to) {
        throw unsupported("getPerformanceReport");
    }

    @Override
    public void recordInvoiceMismatch(Long vendorId, Long invoiceId, String reason) {
        throw unsupported("recordInvoiceMismatch");
    }
}
