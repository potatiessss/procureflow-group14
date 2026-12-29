package com.procureflow.invoice.impl;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MatchStatus;
import com.procureflow.invoice.MismatchResolutionRequest;
import com.procureflow.invoice.Payment;
import com.procureflow.invoice.PaymentStatus;
import com.procureflow.invoice.RecordPaymentRequest;
import com.procureflow.invoice.SchedulePaymentRequest;
import com.procureflow.invoice.ThreeWayMatchRequest;
import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InvoiceServiceImplTest {

    private InvoiceServiceImpl service;
    private StubVendorService vendorService;
    private StubNotificationService notificationService;

    @BeforeEach
    void setUp() {
        vendorService = new StubVendorService(VendorStatus.APPROVED);
        notificationService = new StubNotificationService();
        service = new InvoiceServiceImpl(
                new InMemoryInvoiceRepository(),
                new InMemoryPaymentRepository(),
                vendorService,
                notificationService);
    }

    private InvoiceCaptureRequest validCaptureRequest(String invoiceNumber) {
        return new InvoiceCaptureRequest(
                invoiceNumber,
                1L,
                100L,
                5,
                new BigDecimal("25.00"),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void captureInvoice_validRequest_savesWithCapturedStatusAndTotalAmount() {
        Invoice invoice = service.captureInvoice(validCaptureRequest("INV-001"));

        assertNotNull(invoice.getId());
        assertEquals("INV-001", invoice.getInvoiceNumber());
        assertEquals(new BigDecimal("125.00"), invoice.getTotalAmount());
        assertEquals(InvoiceStatus.CAPTURED, invoice.getStatus());
        assertEquals(MatchStatus.PENDING, invoice.getMatchStatus());
    }

    @Test
    void captureInvoice_duplicateInvoiceNumber_throwsIllegalState() {
        service.captureInvoice(validCaptureRequest("INV-001"));

        assertThrows(IllegalStateException.class,
                () -> service.captureInvoice(validCaptureRequest("INV-001")));
    }

    @Test
    void captureInvoice_invalidInputs_throwsIllegalArgument() {
        InvoiceCaptureRequest blankNumber = new InvoiceCaptureRequest(
                " ", 1L, 100L, 5, new BigDecimal("10.00"),
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertThrows(IllegalArgumentException.class, () -> service.captureInvoice(blankNumber));

        InvoiceCaptureRequest zeroQty = new InvoiceCaptureRequest(
                "INV-002", 1L, 100L, 0, new BigDecimal("10.00"),
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertThrows(IllegalArgumentException.class, () -> service.captureInvoice(zeroQty));

        InvoiceCaptureRequest dueBeforeInvoice = new InvoiceCaptureRequest(
                "INV-003", 1L, 100L, 2, new BigDecimal("10.00"),
                LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 10));
        assertThrows(IllegalArgumentException.class, () -> service.captureInvoice(dueBeforeInvoice));
    }

    @Test
    void captureInvoice_unapprovedVendor_throwsIllegalState() {
        vendorService.setStatus(VendorStatus.SUSPENDED);

        assertThrows(IllegalStateException.class,
                () -> service.captureInvoice(validCaptureRequest("INV-004")));
    }

    @Test
    void getAndListInvoices_returnsSavedInvoicesAndFiltersByStatus() {
        Invoice first = service.captureInvoice(validCaptureRequest("INV-001"));
        service.captureInvoice(validCaptureRequest("INV-002"));

        Invoice fetched = service.getInvoice(first.getId());
        assertEquals("INV-001", fetched.getInvoiceNumber());

        assertEquals(2, service.listInvoices().size());
        assertEquals(2, service.listInvoicesByStatus(InvoiceStatus.CAPTURED).size());
        assertEquals(0, service.listInvoicesByStatus(InvoiceStatus.PAID).size());
    }

    @Test
    void getInvoice_missingId_throwsNoSuchElement() {
        assertThrows(NoSuchElementException.class, () -> service.getInvoice(999L));
    }

    @Test
    void performThreeWayMatch_allMatch_setsMatchedStatus() {
        Invoice captured = service.captureInvoice(validCaptureRequest("INV-010"));

        Invoice matched = service.performThreeWayMatch(
                captured.getId(),
                new ThreeWayMatchRequest(50L, 5, new BigDecimal("25.00"), 5));

        assertEquals(InvoiceStatus.MATCHED, matched.getStatus());
        assertEquals(MatchStatus.MATCHED, matched.getMatchStatus());
        assertEquals(50L, matched.getGoodsReceiptId());
    }

    @Test
    void performThreeWayMatch_flagsQuantityPriceAndBothMismatches() {
        Invoice qtyInv = service.captureInvoice(validCaptureRequest("INV-011"));
        Invoice qtyResult = service.performThreeWayMatch(
                qtyInv.getId(), new ThreeWayMatchRequest(51L, 5, new BigDecimal("25.00"), 3));
        assertEquals(InvoiceStatus.MISMATCH_FLAGGED, qtyResult.getStatus());
        assertEquals(MatchStatus.MISMATCH_QUANTITY, qtyResult.getMatchStatus());

        Invoice priceInv = service.captureInvoice(validCaptureRequest("INV-012"));
        Invoice priceResult = service.performThreeWayMatch(
                priceInv.getId(), new ThreeWayMatchRequest(52L, 5, new BigDecimal("20.00"), 5));
        assertEquals(InvoiceStatus.MISMATCH_FLAGGED, priceResult.getStatus());
        assertEquals(MatchStatus.MISMATCH_PRICE, priceResult.getMatchStatus());

        Invoice bothInv = service.captureInvoice(validCaptureRequest("INV-013"));
        Invoice bothResult = service.performThreeWayMatch(
                bothInv.getId(), new ThreeWayMatchRequest(53L, 4, new BigDecimal("20.00"), 4));
        assertEquals(InvoiceStatus.MISMATCH_FLAGGED, bothResult.getStatus());
        assertEquals(MatchStatus.MISMATCH_BOTH, bothResult.getMatchStatus());
        assertEquals(3, vendorService.getRecordedMismatches().size());
        assertEquals(3, notificationService.getSentAlerts().size());
        assertEquals("INVOICE_MISMATCH:MANAGER", notificationService.getSentAlerts().get(0));
    }

    @Test
    void resolveMismatch_overrideOrReject_updatesStatusCorrectly() {
        Invoice inv1 = service.captureInvoice(validCaptureRequest("INV-014"));
        service.performThreeWayMatch(inv1.getId(), new ThreeWayMatchRequest(54L, 5, new BigDecimal("20.00"), 5));

        Invoice overridden = service.resolveMismatch(
                inv1.getId(), new MismatchResolutionRequest(true, "Approved price variance by manager"));
        assertEquals(InvoiceStatus.MATCHED, overridden.getStatus());
        assertEquals(MatchStatus.RESOLVED, overridden.getMatchStatus());

        Invoice inv2 = service.captureInvoice(validCaptureRequest("INV-015"));
        service.performThreeWayMatch(inv2.getId(), new ThreeWayMatchRequest(55L, 5, new BigDecimal("20.00"), 5));

        Invoice rejected = service.resolveMismatch(
                inv2.getId(), new MismatchResolutionRequest(false, "Vendor overcharged"));
        assertEquals(InvoiceStatus.REJECTED, rejected.getStatus());

        assertEquals(2, notificationService.getRecordedAudits().size());
        assertEquals("INVOICE:" + inv1.getId() + ":MISMATCH_RESOLVED", notificationService.getRecordedAudits().get(0));
        assertEquals("INVOICE:" + inv2.getId() + ":MISMATCH_REJECTED", notificationService.getRecordedAudits().get(1));
    }

    @Test
    void resolveMismatch_whenNotFlagged_throwsIllegalState() {
        Invoice captured = service.captureInvoice(validCaptureRequest("INV-016"));

        assertThrows(IllegalStateException.class, () -> service.resolveMismatch(
                captured.getId(), new MismatchResolutionRequest(true, "Not flagged yet")));
    }

    @Test
    void scheduleAndRecordPayment_endToEnd_marksPaymentAndInvoicePaid() {
        Invoice captured = service.captureInvoice(validCaptureRequest("INV-020"));
        service.performThreeWayMatch(captured.getId(), new ThreeWayMatchRequest(60L, 5, new BigDecimal("25.00"), 5));

        Payment scheduled = service.schedulePayment(
                captured.getId(),
                new SchedulePaymentRequest(LocalDate.of(2026, 12, 28), "BANK_TRANSFER"));

        assertNotNull(scheduled.getId());
        assertEquals(PaymentStatus.SCHEDULED, scheduled.getStatus());
        assertEquals(new BigDecimal("125.00"), scheduled.getAmount());
        assertEquals(InvoiceStatus.PAYMENT_SCHEDULED, service.getInvoice(captured.getId()).getStatus());
        assertEquals(scheduled.getId(), service.getPaymentByInvoice(captured.getId()).getId());
        assertEquals(1, service.listPayments().size());

        Payment paid = service.recordPayment(scheduled.getId(), new RecordPaymentRequest("TXN-998877"));
        assertEquals(PaymentStatus.PAID, paid.getStatus());
        assertEquals("TXN-998877", paid.getPaymentReference());
        assertNotNull(paid.getPaidAt());
        assertEquals(InvoiceStatus.PAID, service.getInvoice(captured.getId()).getStatus());
        assertEquals(List.of("INVOICE:" + captured.getId() + ":PAYMENT_RECORDED"),
                notificationService.getRecordedAudits());
    }

    @Test
    void schedulePayment_unmatchedOrDuplicate_throwsIllegalState() {
        Invoice captured = service.captureInvoice(validCaptureRequest("INV-021"));
        assertThrows(IllegalStateException.class, () -> service.schedulePayment(
                captured.getId(),
                new SchedulePaymentRequest(LocalDate.of(2026, 12, 28), "BANK_TRANSFER")));

        service.performThreeWayMatch(captured.getId(), new ThreeWayMatchRequest(61L, 5, new BigDecimal("25.00"), 5));
        service.schedulePayment(captured.getId(), new SchedulePaymentRequest(LocalDate.of(2026, 12, 28), "BANK_TRANSFER"));

        assertThrows(IllegalStateException.class, () -> service.schedulePayment(
                captured.getId(),
                new SchedulePaymentRequest(LocalDate.of(2026, 12, 29), "CHEQUE")));
    }

    @Test
    void recordPayment_alreadyPaidOrBlankReference_throwsException() {
        Invoice captured = service.captureInvoice(validCaptureRequest("INV-022"));
        service.performThreeWayMatch(captured.getId(), new ThreeWayMatchRequest(62L, 5, new BigDecimal("25.00"), 5));
        Payment scheduled = service.schedulePayment(
                captured.getId(),
                new SchedulePaymentRequest(LocalDate.of(2026, 12, 28), "BANK_TRANSFER"));

        assertThrows(IllegalArgumentException.class,
                () -> service.recordPayment(scheduled.getId(), new RecordPaymentRequest(" ")));

        service.recordPayment(scheduled.getId(), new RecordPaymentRequest("TXN-111"));
        assertThrows(IllegalStateException.class,
                () -> service.recordPayment(scheduled.getId(), new RecordPaymentRequest("TXN-222")));
    }

    private static class StubNotificationService implements NotificationService {
        private final List<String> sentAlerts = new ArrayList<>();
        private final List<String> recordedAudits = new ArrayList<>();

        List<String> getSentAlerts() {
            return sentAlerts;
        }

        List<String> getRecordedAudits() {
            return recordedAudits;
        }

        @Override
        public void sendAlert(String eventType, String recipientRole, String message) {
            sentAlerts.add(eventType + ":" + recipientRole);
        }

        @Override
        public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
            recordedAudits.add(entityType + ":" + entityId + ":" + action);
        }

        @Override
        public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
            throw new UnsupportedOperationException();
        }
    }

    private static class StubVendorService implements VendorService {
        private VendorStatus status;
        private final List<String> recordedMismatches = new ArrayList<>();

        StubVendorService(VendorStatus status) {
            this.status = status;
        }

        void setStatus(VendorStatus status) {
            this.status = status;
        }

        List<String> getRecordedMismatches() {
            return recordedMismatches;
        }

        @Override
        public boolean isVendorActive(Long id) {
            return status == VendorStatus.APPROVED;
        }

        @Override
        public void recordInvoiceMismatch(Long vendorId, Long invoiceId, String reason) {
            recordedMismatches.add(vendorId + ":" + invoiceId + ":" + reason);
        }

        @Override
        public VendorResponse getVendor(Long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse registerVendor(VendorRequest request, List<VendorDocument> documents, String officer) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse approveVendor(Long id, String manager) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse rejectVendor(Long id, String manager, String reason) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorRating rateVendor(Long vendorId, Long purchaseOrderId, int score, String comment, String officer) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse suspendVendor(Long id, String admin, String reason, LocalDate endDate) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse blacklistVendor(Long id, String admin, String reason) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorResponse reactivateVendor(Long id, String actor) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void reactivateExpiredSuspensions(LocalDate today) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorPerformanceReport getPerformanceReport(Long vendorIdOrNull, LocalDate from, LocalDate to) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<VendorResponse> listVendors() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<VendorResponse> listApprovedVendors() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void recordDelivery(Long vendorId, Long purchaseOrderId, LocalDate expectedDate, LocalDate receivedDate) {
            throw new UnsupportedOperationException();
        }
    }
}
