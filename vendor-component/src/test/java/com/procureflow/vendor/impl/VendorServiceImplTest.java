package com.procureflow.vendor.impl;

import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorStatus;
import com.procureflow.vendor.exception.AlreadyRatedException;
import com.procureflow.vendor.exception.CannotReactivateException;
import com.procureflow.vendor.exception.DeliveryNotRecordedException;
import com.procureflow.vendor.exception.DuplicateVendorException;
import com.procureflow.vendor.exception.InvalidDateRangeException;
import com.procureflow.vendor.exception.InvalidVendorStateException;
import com.procureflow.vendor.exception.VendorDocumentException;
import com.procureflow.vendor.exception.VendorValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VendorServiceImplTest {

    private FakeWorkflowService workflowService;
    private FakeNotificationService notificationService;
    private VendorServiceImpl service;

    @BeforeEach
    void setUp() {
        workflowService = new FakeWorkflowService();
        notificationService = new FakeNotificationService();
        service = new VendorServiceImpl(
                new InMemoryVendorRepository(),
                new InMemoryVendorDocumentRepository(),
                new InMemoryVendorRatingRepository(),
                new InMemoryVendorDeliveryRepository(),
                new InMemoryVendorInvoiceMismatchRepository(),
                workflowService,
                notificationService,
                new VendorDocumentVerifier());
    }

    private VendorRequest validRequest(String regNo) {
        return new VendorRequest("Acme Supplies", regNo, "acme@example.com", "0123456789", "123 Main St");
    }

    private List<VendorDocument> validDocuments() {
        List<VendorDocument> documents = new ArrayList<>();
        documents.add(VendorDocument.builder()
                .type(DocumentType.BUSINESS_REGISTRATION)
                .fileName("registration.pdf")
                .contentType("application/pdf")
                .sizeBytes(1024)
                .build());
        documents.add(VendorDocument.builder()
                .type(DocumentType.BANK_DETAILS)
                .fileName("bank.pdf")
                .contentType("application/pdf")
                .sizeBytes(1024)
                .build());
        return documents;
    }

    private VendorResponse registerSample(String regNo) {
        return service.registerVendor(validRequest(regNo), validDocuments(), "officer1");
    }

    private VendorResponse registerAndApprove(String regNo) {
        VendorResponse vendor = registerSample(regNo);
        return service.approveVendor(vendor.id(), "manager1");
    }

    // ---- UC1.1 Register vendor with document verification ----

    @Test
    void uc1_1_registersVendorAsPendingWithDocuments() {
        VendorResponse vendor = registerSample("REG-001");

        assertEquals(VendorStatus.PENDING, vendor.status());
        assertEquals(0, vendor.ratingCount());
        assertEquals("Acme Supplies", vendor.name());
    }

    @Test
    void uc1_1_rejectsEmptyRequiredFields() {
        VendorRequest request = new VendorRequest("", "REG-002", "", "0123456789", null);

        VendorValidationException ex = assertThrows(VendorValidationException.class,
                () -> service.registerVendor(request, validDocuments(), "officer1"));

        assertTrue(ex.getEmptyFields().contains("name"));
        assertTrue(ex.getEmptyFields().contains("email"));
        assertTrue(ex.getEmptyFields().contains("address"));
        assertFalse(ex.getEmptyFields().contains("phone"));
    }

    @Test
    void uc1_1_rejectsDuplicateRegistrationNumber() {
        registerSample("REG-003");

        assertThrows(DuplicateVendorException.class,
                () -> service.registerVendor(validRequest("REG-003"), validDocuments(), "officer1"));
    }

    @Test
    void uc1_1_rejectsMissingRequiredDocumentType() {
        List<VendorDocument> onlyOneDoc = List.of(validDocuments().get(0));

        assertThrows(VendorDocumentException.class,
                () -> service.registerVendor(validRequest("REG-004"), onlyOneDoc, "officer1"));
    }

    @Test
    void uc1_1_rejectsUnsupportedContentType() {
        List<VendorDocument> documents = validDocuments();
        documents.get(0).setContentType("application/zip");

        assertThrows(VendorDocumentException.class,
                () -> service.registerVendor(validRequest("REG-005"), documents, "officer1"));
    }

    @Test
    void uc1_1_rejectsOversizedDocument() {
        List<VendorDocument> documents = validDocuments();
        documents.get(0).setSizeBytes(6L * 1024 * 1024);

        assertThrows(VendorDocumentException.class,
                () -> service.registerVendor(validRequest("REG-006"), documents, "officer1"));
    }

    @Test
    void uc1_1_rejectsExpiredDocument() {
        List<VendorDocument> documents = validDocuments();
        documents.get(0).setExpiryDate(LocalDate.now().minusDays(1));

        assertThrows(VendorDocumentException.class,
                () -> service.registerVendor(validRequest("REG-007"), documents, "officer1"));
    }

    @Test
    void uc1_1_documentVerificationListsEveryProblem() {
        List<VendorDocument> documents = validDocuments();
        documents.get(0).setContentType("application/zip");
        documents.get(1).setSizeBytes(6L * 1024 * 1024);

        VendorDocumentException ex = assertThrows(VendorDocumentException.class,
                () -> service.registerVendor(validRequest("REG-008"), documents, "officer1"));

        assertTrue(ex.getProblems().size() >= 2);
    }

    @Test
    void uc1_1_startsApprovalWorkflowAndStoresApprovalId() {
        VendorResponse vendor = registerSample("REG-009");

        assertEquals(1L, vendor.approvalRequestId());
    }

    @Test
    void uc1_1_recordsAuditOnRegistration() {
        VendorResponse vendor = registerSample("REG-010");

        assertFalse(notificationService.getAuditTrail("VENDOR", vendor.id()).isEmpty());
        assertEquals("REGISTERED", notificationService.getAuditTrail("VENDOR", vendor.id()).get(0).action());
    }

    // ---- UC1.2 Approve or reject ----

    @Test
    void uc1_2_approvesPendingVendor() {
        VendorResponse vendor = registerSample("REG-011");

        VendorResponse approved = service.approveVendor(vendor.id(), "manager1");

        assertEquals(VendorStatus.APPROVED, approved.status());
    }

    @Test
    void uc1_2_onlyPendingVendorsCanBeApproved() {
        VendorResponse vendor = registerAndApprove("REG-012");

        InvalidVendorStateException ex = assertThrows(InvalidVendorStateException.class,
                () -> service.approveVendor(vendor.id(), "manager1"));
        assertEquals(VendorStatus.APPROVED, ex.getCurrentStatus());
    }

    @Test
    void uc1_2_rejectsPendingVendorWithReason() {
        VendorResponse vendor = registerSample("REG-013");

        VendorResponse rejected = service.rejectVendor(vendor.id(), "manager1", "late paperwork");

        assertEquals(VendorStatus.REJECTED, rejected.status());
    }

    @Test
    void uc1_2_rejectRequiresNonEmptyReason() {
        VendorResponse vendor = registerSample("REG-014");

        assertThrows(IllegalArgumentException.class, () -> service.rejectVendor(vendor.id(), "manager1", " "));
    }

    @Test
    void uc1_2_onlyPendingVendorsCanBeRejected() {
        VendorResponse vendor = registerAndApprove("REG-015");

        assertThrows(InvalidVendorStateException.class,
                () -> service.rejectVendor(vendor.id(), "manager1", "too late"));
    }

    @Test
    void uc1_2_approvalSendsAlertToEmployeeRole() {
        VendorResponse vendor = registerSample("REG-016");

        service.approveVendor(vendor.id(), "manager1");

        assertTrue(notificationService.alerts.stream().anyMatch(a -> a.contains("EMPLOYEE") && a.contains("approved")));
    }

    @Test
    void uc1_2_rejectionSendsAlertWithReason() {
        VendorResponse vendor = registerSample("REG-017");

        service.rejectVendor(vendor.id(), "manager1", "bad paperwork");

        assertTrue(notificationService.alerts.stream().anyMatch(a -> a.contains("bad paperwork")));
    }

    // ---- UC1.3 Rate vendor after delivery ----

    @Test
    void uc1_3_onlyApprovedVendorsCanBeRated() {
        VendorResponse vendor = registerSample("REG-018");

        assertThrows(InvalidVendorStateException.class,
                () -> service.rateVendor(vendor.id(), 1L, 4, "good", "officer1"));
    }

    @Test
    void uc1_3_ratingRequiresRecordedDelivery() {
        VendorResponse vendor = registerAndApprove("REG-019");

        assertThrows(DeliveryNotRecordedException.class,
                () -> service.rateVendor(vendor.id(), 1L, 4, "good", "officer1"));
    }

    @Test
    void uc1_3_cannotRateSameOrderTwice() {
        VendorResponse vendor = registerAndApprove("REG-020");
        service.recordDelivery(vendor.id(), 1L, LocalDate.now(), LocalDate.now());
        service.rateVendor(vendor.id(), 1L, 4, "good", "officer1");

        AlreadyRatedException ex = assertThrows(AlreadyRatedException.class,
                () -> service.rateVendor(vendor.id(), 1L, 5, "again", "officer1"));
        assertEquals(4, ex.getExistingRating().getScore());
    }

    @Test
    void uc1_3_scoreMustBeBetweenOneAndFive() {
        VendorResponse vendor = registerAndApprove("REG-021");
        service.recordDelivery(vendor.id(), 1L, LocalDate.now(), LocalDate.now());

        assertThrows(IllegalArgumentException.class, () -> service.rateVendor(vendor.id(), 1L, 0, "bad", "officer1"));
        assertThrows(IllegalArgumentException.class, () -> service.rateVendor(vendor.id(), 1L, 6, "bad", "officer1"));
    }

    @Test
    void uc1_3_ratingIsARunningAverage() {
        VendorResponse vendor = registerAndApprove("REG-022");
        service.recordDelivery(vendor.id(), 1L, LocalDate.now(), LocalDate.now());
        service.recordDelivery(vendor.id(), 2L, LocalDate.now(), LocalDate.now());

        service.rateVendor(vendor.id(), 1L, 4, "ok", "officer1");
        service.rateVendor(vendor.id(), 2L, 2, "meh", "officer1");

        VendorResponse rated = service.getVendor(vendor.id());
        assertEquals(3.0, rated.rating());
        assertEquals(2, rated.ratingCount());
    }

    // ---- UC1.4 Suspend, blacklist or reactivate ----

    @Test
    void uc1_4_onlyApprovedVendorsCanBeSuspended() {
        VendorResponse vendor = registerSample("REG-023");

        assertThrows(InvalidVendorStateException.class,
                () -> service.suspendVendor(vendor.id(), "admin1", "quality issue", LocalDate.now().plusDays(5)));
    }

    @Test
    void uc1_4_suspendRequiresReasonAndFutureEndDate() {
        VendorResponse vendor = registerAndApprove("REG-024");

        assertThrows(IllegalArgumentException.class,
                () -> service.suspendVendor(vendor.id(), "admin1", " ", LocalDate.now().plusDays(5)));
        assertThrows(IllegalArgumentException.class,
                () -> service.suspendVendor(vendor.id(), "admin1", "quality issue", LocalDate.now()));
        assertThrows(IllegalArgumentException.class,
                () -> service.suspendVendor(vendor.id(), "admin1", "quality issue", null));
    }

    @Test
    void uc1_4_blacklistFromApprovedOrSuspended() {
        VendorResponse approved = registerAndApprove("REG-025");
        VendorResponse blacklisted = service.blacklistVendor(approved.id(), "admin1", "fraud");
        assertEquals(VendorStatus.BLACKLISTED, blacklisted.status());

        VendorResponse suspendedVendor = registerAndApprove("REG-026");
        service.suspendVendor(suspendedVendor.id(), "admin1", "quality issue", LocalDate.now().plusDays(5));
        VendorResponse blacklistedFromSuspended = service.blacklistVendor(suspendedVendor.id(), "admin1", "fraud");
        assertEquals(VendorStatus.BLACKLISTED, blacklistedFromSuspended.status());
    }

    @Test
    void uc1_4_blacklistRequiresReason() {
        VendorResponse vendor = registerAndApprove("REG-027");

        assertThrows(IllegalArgumentException.class, () -> service.blacklistVendor(vendor.id(), "admin1", ""));
    }

    @Test
    void uc1_4_blacklistedVendorCannotBeReactivated() {
        VendorResponse vendor = registerAndApprove("REG-028");
        service.blacklistVendor(vendor.id(), "admin1", "fraud");

        assertThrows(CannotReactivateException.class, () -> service.reactivateVendor(vendor.id(), "admin1"));
    }

    @Test
    void uc1_4_onlySuspendedVendorsCanBeReactivated() {
        VendorResponse vendor = registerAndApprove("REG-029");

        assertThrows(InvalidVendorStateException.class, () -> service.reactivateVendor(vendor.id(), "admin1"));
    }

    @Test
    void uc1_4_reactivatingReturnsVendorToApproved() {
        VendorResponse vendor = registerAndApprove("REG-030");
        service.suspendVendor(vendor.id(), "admin1", "quality issue", LocalDate.now().plusDays(5));

        VendorResponse reactivated = service.reactivateVendor(vendor.id(), "admin1");

        assertEquals(VendorStatus.APPROVED, reactivated.status());
    }

    @Test
    void uc1_4_reactivateExpiredSuspensionsBulkReactivates() {
        VendorResponse vendor = registerAndApprove("REG-031");
        service.suspendVendor(vendor.id(), "admin1", "quality issue", LocalDate.now().plusDays(1));

        service.reactivateExpiredSuspensions(LocalDate.now().plusDays(2));

        VendorResponse afterSweep = service.getVendor(vendor.id());
        assertEquals(VendorStatus.APPROVED, afterSweep.status());
    }

    // ---- UC1.5 Performance report ----

    @Test
    void uc1_5_rejectsEndDateBeforeStartDate() {
        assertThrows(InvalidDateRangeException.class,
                () -> service.getPerformanceReport(null, LocalDate.now(), LocalDate.now().minusDays(1)));
    }

    @Test
    void uc1_5_reportReflectsOnlyDataInRange() {
        VendorResponse vendor = registerAndApprove("REG-032");
        service.recordDelivery(vendor.id(), 1L, LocalDate.now(), LocalDate.now());
        service.rateVendor(vendor.id(), 1L, 5, "great", "officer1");
        service.recordInvoiceMismatch(vendor.id(), 99L, "quantity mismatch");

        VendorPerformanceReport report = service.getPerformanceReport(
                vendor.id(), LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));

        assertFalse(report.noActivity());
        assertEquals(1, report.entries().size());
        assertEquals(5.0, report.entries().get(0).averageRating());
        assertEquals(1, report.entries().get(0).ratedOrderCount());
        assertEquals(1, report.entries().get(0).deliveryCount());
        assertEquals(1.0, report.entries().get(0).onTimeDeliveryRate());
        assertEquals(1, report.entries().get(0).mismatchCount());
    }

    @Test
    void uc1_5_dataOutsideRangeIsExcluded() {
        VendorResponse vendor = registerAndApprove("REG-033");
        service.recordDelivery(vendor.id(), 1L, LocalDate.now(), LocalDate.now());
        service.rateVendor(vendor.id(), 1L, 5, "great", "officer1");

        VendorPerformanceReport report = service.getPerformanceReport(
                vendor.id(), LocalDate.now().minusDays(10), LocalDate.now().minusDays(5));

        assertTrue(report.noActivity());
        assertTrue(report.entries().isEmpty());
    }

    @Test
    void uc1_5_reportSortsByAverageRatingDescending() {
        VendorResponse low = registerAndApprove("REG-034");
        service.recordDelivery(low.id(), 1L, LocalDate.now(), LocalDate.now());
        service.rateVendor(low.id(), 1L, 2, "meh", "officer1");

        VendorResponse high = registerAndApprove("REG-035");
        service.recordDelivery(high.id(), 1L, LocalDate.now(), LocalDate.now());
        service.rateVendor(high.id(), 1L, 5, "great", "officer1");

        VendorPerformanceReport report = service.getPerformanceReport(
                null, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));

        assertEquals(2, report.entries().size());
        assertEquals(high.id(), report.entries().get(0).vendorId());
        assertEquals(low.id(), report.entries().get(1).vendorId());
    }

    @Test
    void uc1_5_emptyReportFlagsNoActivity() {
        registerAndApprove("REG-036");

        VendorPerformanceReport report = service.getPerformanceReport(
                null, LocalDate.now().minusDays(1), LocalDate.now().plusDays(1));

        assertTrue(report.noActivity());
        assertTrue(report.entries().isEmpty());
    }

    // ---- Cross-module helper methods ----

    @Test
    void isVendorActiveTrueOnlyWhenApproved() {
        VendorResponse pending = registerSample("REG-037");
        assertFalse(service.isVendorActive(pending.id()));

        VendorResponse approved = registerAndApprove("REG-038");
        assertTrue(service.isVendorActive(approved.id()));

        assertFalse(service.isVendorActive(99999L));
    }

    @Test
    void listApprovedVendorsOnlyReturnsApproved() {
        registerSample("REG-039");
        VendorResponse approved = registerAndApprove("REG-040");

        List<VendorResponse> approvedVendors = service.listApprovedVendors();

        assertEquals(1, approvedVendors.size());
        assertEquals(approved.id(), approvedVendors.get(0).id());
    }

    @Test
    void recordDeliveryThenRateVendorEndToEnd() {
        VendorResponse vendor = registerAndApprove("REG-041");

        service.recordDelivery(vendor.id(), 5L, LocalDate.now().minusDays(1), LocalDate.now());
        VendorRating rating = service.rateVendor(vendor.id(), 5L, 3, "ok", "officer1");

        assertEquals(3, rating.getScore());
        assertEquals(5L, rating.getPurchaseOrderId());
    }
}
