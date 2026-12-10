package com.procureflow.vendor.impl;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VendorServiceImplTest {

    private VendorRepository repository;
    private VendorServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryVendorRepository();
        service = new VendorServiceImpl(repository);
    }

    private Vendor registerSample() {
        return service.registerVendor(new VendorRequest("Acme Supplies", "REG-001", "acme@example.com", "0123456789"));
    }

    @Test
    void registerVendorStartsAsPending() {
        Vendor vendor = registerSample();
        assertEquals(VendorStatus.PENDING, vendor.getStatus());
        assertEquals(0, vendor.getRatingCount());
    }

    @Test
    void onlyPendingVendorsCanBeApproved() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());

        assertThrows(IllegalStateException.class, () -> service.approveVendor(vendor.getId()));
    }

    @Test
    void onlyPendingVendorsCanBeRejected() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());

        assertThrows(IllegalStateException.class, () -> service.rejectVendor(vendor.getId(), "late paperwork"));
    }

    @Test
    void onlyApprovedVendorsCanBeRated() {
        Vendor vendor = registerSample();

        assertThrows(IllegalStateException.class, () -> service.rateVendor(vendor.getId(), 4));
    }

    @Test
    void onlyApprovedVendorsCanBeSuspended() {
        Vendor vendor = registerSample();

        assertThrows(IllegalStateException.class, () -> service.suspendVendor(vendor.getId(), "quality issue"));
    }

    @Test
    void ratingScoreMustBeBetweenOneAndFive() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());

        assertThrows(IllegalArgumentException.class, () -> service.rateVendor(vendor.getId(), 0));
        assertThrows(IllegalArgumentException.class, () -> service.rateVendor(vendor.getId(), 6));
    }

    @Test
    void ratingIsARunningAverage() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());

        service.rateVendor(vendor.getId(), 4);
        service.rateVendor(vendor.getId(), 2);

        Vendor rated = service.getVendor(vendor.getId());
        assertEquals(3.0, rated.getRating());
        assertEquals(2, rated.getRatingCount());
    }

    @Test
    void blacklistedVendorCannotBeReactivated() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());
        service.blacklistVendor(vendor.getId(), "fraud investigation");

        assertThrows(IllegalStateException.class, () -> service.rateVendor(vendor.getId(), 5));
        assertThrows(IllegalStateException.class, () -> service.suspendVendor(vendor.getId(), "n/a"));
        assertThrows(IllegalStateException.class, () -> service.blacklistVendor(vendor.getId(), "again"));
        assertThrows(IllegalStateException.class, () -> service.reinstateVendor(vendor.getId()));
    }

    @Test
    void onlySuspendedVendorsCanBeReinstated() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());

        assertThrows(IllegalStateException.class, () -> service.reinstateVendor(vendor.getId()));
    }

    @Test
    void reinstatingASuspendedVendorReturnsItToApproved() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());
        service.suspendVendor(vendor.getId(), "quality issue");

        Vendor reinstated = service.reinstateVendor(vendor.getId());
        assertEquals(VendorStatus.APPROVED, reinstated.getStatus());
    }

    @Test
    void performanceReportReflectsCurrentState() {
        Vendor vendor = registerSample();
        service.approveVendor(vendor.getId());
        service.rateVendor(vendor.getId(), 5);

        VendorPerformanceReport report = service.getPerformanceReport(vendor.getId());
        assertEquals(VendorStatus.APPROVED, report.status());
        assertEquals(5.0, report.averageRating());
        assertEquals(1, report.ratingCount());
    }
}
