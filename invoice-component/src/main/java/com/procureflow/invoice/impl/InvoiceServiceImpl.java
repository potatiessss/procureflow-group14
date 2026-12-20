package com.procureflow.invoice.impl;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceService;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MatchStatus;
import com.procureflow.invoice.MismatchResolutionRequest;
import com.procureflow.invoice.Payment;
import com.procureflow.invoice.RecordPaymentRequest;
import com.procureflow.invoice.SchedulePaymentRequest;
import com.procureflow.invoice.ThreeWayMatchRequest;
import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final VendorService vendorService;

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository) {
        this(invoiceRepository, null);
    }

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository, VendorService vendorService) {
        this.invoiceRepository = invoiceRepository;
        this.vendorService = vendorService;
    }

    @Override
    public Invoice captureInvoice(InvoiceCaptureRequest request) {
        validateCaptureRequest(request);
        validateApprovedVendor(request.vendorId());

        if (invoiceRepository.findByInvoiceNumber(request.invoiceNumber()).isPresent()) {
            throw new IllegalStateException("Invoice number already exists: " + request.invoiceNumber());
        }

        BigDecimal totalAmount = request.invoicedUnitPrice()
                .multiply(BigDecimal.valueOf(request.invoicedQuantity()));
        LocalDateTime now = LocalDateTime.now();

        Invoice invoice = Invoice.builder()
                .invoiceNumber(request.invoiceNumber().trim())
                .vendorId(request.vendorId())
                .purchaseOrderId(request.purchaseOrderId())
                .invoicedQuantity(request.invoicedQuantity())
                .invoicedUnitPrice(request.invoicedUnitPrice())
                .totalAmount(totalAmount)
                .invoiceDate(request.invoiceDate())
                .dueDate(request.dueDate())
                .status(InvoiceStatus.CAPTURED)
                .matchStatus(MatchStatus.PENDING)
                .createdAt(now)
                .updatedAt(now)
                .build();

        return invoiceRepository.save(invoice);
    }

    @Override
    public Invoice getInvoice(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Invoice not found: " + id));
    }

    @Override
    public List<Invoice> listInvoices() {
        return invoiceRepository.findAll();
    }

    @Override
    public List<Invoice> listInvoicesByStatus(InvoiceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Invoice status is required");
        }
        return invoiceRepository.findByStatus(status);
    }

    @Override
    public Invoice performThreeWayMatch(Long invoiceId, ThreeWayMatchRequest request) {
        throw new UnsupportedOperationException("3-way match will be implemented in Step 4");
    }

    @Override
    public Invoice resolveMismatch(Long invoiceId, MismatchResolutionRequest request) {
        throw new UnsupportedOperationException("Mismatch resolution will be implemented in Step 4");
    }

    @Override
    public Payment schedulePayment(Long invoiceId, SchedulePaymentRequest request) {
        throw new UnsupportedOperationException("Payment scheduling will be implemented in Step 6");
    }

    @Override
    public Payment getPaymentByInvoice(Long invoiceId) {
        throw new UnsupportedOperationException("Payment lookup will be implemented in Step 6");
    }

    @Override
    public List<Payment> listPayments() {
        throw new UnsupportedOperationException("Payment listing will be implemented in Step 6");
    }

    @Override
    public Payment recordPayment(Long paymentId, RecordPaymentRequest request) {
        throw new UnsupportedOperationException("Payment recording will be implemented in Step 6");
    }

    private void validateCaptureRequest(InvoiceCaptureRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Invoice capture request is required");
        }
        if (request.invoiceNumber() == null || request.invoiceNumber().isBlank()) {
            throw new IllegalArgumentException("Invoice number is required");
        }
        if (request.vendorId() == null) {
            throw new IllegalArgumentException("Vendor ID is required");
        }
        if (request.purchaseOrderId() == null) {
            throw new IllegalArgumentException("Purchase order ID is required");
        }
        if (request.invoicedQuantity() <= 0) {
            throw new IllegalArgumentException("Invoiced quantity must be greater than 0");
        }
        if (request.invoicedUnitPrice() == null || request.invoicedUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Invoiced unit price must be greater than 0");
        }
        if (request.invoiceDate() == null || request.dueDate() == null) {
            throw new IllegalArgumentException("Invoice date and due date are required");
        }
        if (request.dueDate().isBefore(request.invoiceDate())) {
            throw new IllegalArgumentException("Due date cannot be before invoice date");
        }
    }

    private void validateApprovedVendor(Long vendorId) {
        if (vendorService == null) {
            return;
        }
        Vendor vendor = vendorService.getVendor(vendorId);
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new IllegalStateException("Vendor must be APPROVED before capturing an invoice: " + vendorId);
        }
    }
}
