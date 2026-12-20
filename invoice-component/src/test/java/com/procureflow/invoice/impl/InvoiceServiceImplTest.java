package com.procureflow.invoice.impl;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MatchStatus;
import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InvoiceServiceImplTest {

    private InvoiceServiceImpl service;
    private StubVendorService vendorService;

    @BeforeEach
    void setUp() {
        vendorService = new StubVendorService(VendorStatus.APPROVED);
        service = new InvoiceServiceImpl(new InMemoryInvoiceRepository(), vendorService);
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

    private static class StubVendorService implements VendorService {
        private VendorStatus status;

        StubVendorService(VendorStatus status) {
            this.status = status;
        }

        void setStatus(VendorStatus status) {
            this.status = status;
        }

        @Override
        public Vendor getVendor(Long id) {
            return Vendor.builder().id(id).name("Acme").status(status).build();
        }

        @Override
        public Vendor registerVendor(VendorRequest request) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor approveVendor(Long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor rejectVendor(Long id, String reason) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor rateVendor(Long id, int score) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor suspendVendor(Long id, String reason) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor reinstateVendor(Long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Vendor blacklistVendor(Long id, String reason) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Vendor> listVendors() {
            throw new UnsupportedOperationException();
        }

        @Override
        public VendorPerformanceReport getPerformanceReport(Long id) {
            throw new UnsupportedOperationException();
        }
    }
}
