package com.procureflow.invoice.impl;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceService;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MatchStatus;
import com.procureflow.invoice.MismatchResolutionRequest;
import com.procureflow.invoice.Payment;
import com.procureflow.invoice.PaymentStatus;
import com.procureflow.invoice.RecordPaymentRequest;
import com.procureflow.invoice.SchedulePaymentRequest;
import com.procureflow.invoice.ThreeWayMatchRequest;
import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

public class InvoiceServiceImpl implements InvoiceService {

    private static final String ENTITY_TYPE_INVOICE = "INVOICE";
    private static final String DEFAULT_ACTOR = "system";

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final VendorService vendorService;
    private final NotificationService notificationService;

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository, PaymentRepository paymentRepository) {
        this(invoiceRepository, paymentRepository, null, null);
    }

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            VendorService vendorService) {
        this(invoiceRepository, paymentRepository, vendorService, null);
    }

    public InvoiceServiceImpl(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            VendorService vendorService,
            NotificationService notificationService) {
        this.invoiceRepository = invoiceRepository;
        this.paymentRepository = paymentRepository;
        this.vendorService = vendorService;
        this.notificationService = notificationService;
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
        validateThreeWayMatchRequest(request);
        Invoice invoice = getInvoice(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.CAPTURED) {
            throw new IllegalStateException("3-way match can only be performed on CAPTURED invoices: " + invoiceId);
        }

        boolean quantityMatches = invoice.getInvoicedQuantity() == request.poQuantity()
                && invoice.getInvoicedQuantity() == request.receivedQuantity();
        boolean priceMatches = invoice.getInvoicedUnitPrice().compareTo(request.poUnitPrice()) == 0;

        invoice.setGoodsReceiptId(request.goodsReceiptId());
        if (quantityMatches && priceMatches) {
            invoice.setMatchStatus(MatchStatus.MATCHED);
            invoice.setStatus(InvoiceStatus.MATCHED);
            invoice.setMismatchReason(null);
        } else if (!quantityMatches && !priceMatches) {
            invoice.setMatchStatus(MatchStatus.MISMATCH_BOTH);
            invoice.setStatus(InvoiceStatus.MISMATCH_FLAGGED);
            invoice.setMismatchReason(String.format(
                    "Quantity mismatch (invoiced=%d, po=%d, received=%d) and price mismatch (invoiced=%s, po=%s)",
                    invoice.getInvoicedQuantity(), request.poQuantity(), request.receivedQuantity(),
                    invoice.getInvoicedUnitPrice(), request.poUnitPrice()));
        } else if (!quantityMatches) {
            invoice.setMatchStatus(MatchStatus.MISMATCH_QUANTITY);
            invoice.setStatus(InvoiceStatus.MISMATCH_FLAGGED);
            invoice.setMismatchReason(String.format(
                    "Quantity mismatch (invoiced=%d, po=%d, received=%d)",
                    invoice.getInvoicedQuantity(), request.poQuantity(), request.receivedQuantity()));
        } else {
            invoice.setMatchStatus(MatchStatus.MISMATCH_PRICE);
            invoice.setStatus(InvoiceStatus.MISMATCH_FLAGGED);
            invoice.setMismatchReason(String.format(
                    "Price mismatch (invoiced=%s, po=%s)",
                    invoice.getInvoicedUnitPrice(), request.poUnitPrice()));
        }

        invoice.setUpdatedAt(LocalDateTime.now());
        Invoice saved = invoiceRepository.save(invoice);
        if (saved.getStatus() == InvoiceStatus.MISMATCH_FLAGGED) {
            if (vendorService != null) {
                vendorService.recordInvoiceMismatch(saved.getVendorId(), saved.getId(), saved.getMismatchReason());
            }
            if (notificationService != null) {
                notificationService.sendAlert(
                        "INVOICE_MISMATCH",
                        "MANAGER",
                        "Invoice " + saved.getInvoiceNumber() + " flagged for mismatch: " + saved.getMismatchReason());
            }
        }
        return saved;
    }

    @Override
    public Invoice resolveMismatch(Long invoiceId, MismatchResolutionRequest request) {
        if (request == null || request.resolutionNotes() == null || request.resolutionNotes().isBlank()) {
            throw new IllegalArgumentException("Resolution notes are required");
        }
        Invoice invoice = getInvoice(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.MISMATCH_FLAGGED) {
            throw new IllegalStateException("Only MISMATCH_FLAGGED invoices can be resolved: " + invoiceId);
        }

        invoice.setResolutionNotes(request.resolutionNotes().trim());
        if (request.approveOverride()) {
            invoice.setMatchStatus(MatchStatus.RESOLVED);
            invoice.setStatus(InvoiceStatus.MATCHED);
        } else {
            invoice.setStatus(InvoiceStatus.REJECTED);
        }

        invoice.setUpdatedAt(LocalDateTime.now());
        Invoice saved = invoiceRepository.save(invoice);
        String action = request.approveOverride() ? "MISMATCH_RESOLVED" : "MISMATCH_REJECTED";
        recordAudit(saved.getId(), action, saved.getResolutionNotes());
        return saved;
    }

    @Override
    public Payment schedulePayment(Long invoiceId, SchedulePaymentRequest request) {
        if (request == null || request.scheduledDate() == null) {
            throw new IllegalArgumentException("Scheduled date is required");
        }
        if (request.paymentMethod() == null || request.paymentMethod().isBlank()) {
            throw new IllegalArgumentException("Payment method is required");
        }

        Invoice invoice = getInvoice(invoiceId);
        if (invoice.getStatus() != InvoiceStatus.MATCHED
                || (invoice.getMatchStatus() != MatchStatus.MATCHED
                    && invoice.getMatchStatus() != MatchStatus.RESOLVED)) {
            throw new IllegalStateException("Payment can only be scheduled for MATCHED or RESOLVED invoices: " + invoiceId);
        }

        paymentRepository.findByInvoiceId(invoiceId).ifPresent(existing -> {
            if (existing.getStatus() != PaymentStatus.CANCELLED) {
                throw new IllegalStateException("Payment is already scheduled or paid for invoice: " + invoiceId);
            }
        });

        LocalDateTime now = LocalDateTime.now();
        Payment payment = Payment.builder()
                .invoiceId(invoice.getId())
                .purchaseOrderId(invoice.getPurchaseOrderId())
                .amount(invoice.getTotalAmount())
                .scheduledDate(request.scheduledDate())
                .paymentMethod(request.paymentMethod().trim())
                .status(PaymentStatus.SCHEDULED)
                .createdAt(now)
                .build();

        Payment saved = paymentRepository.save(payment);
        invoice.setStatus(InvoiceStatus.PAYMENT_SCHEDULED);
        invoice.setUpdatedAt(now);
        invoiceRepository.save(invoice);
        return saved;
    }

    @Override
    public Payment getPaymentByInvoice(Long invoiceId) {
        return paymentRepository.findByInvoiceId(invoiceId)
                .orElseThrow(() -> new NoSuchElementException("Payment not found for invoice: " + invoiceId));
    }

    @Override
    public List<Payment> listPayments() {
        return paymentRepository.findAll();
    }

    @Override
    public Payment recordPayment(Long paymentId, RecordPaymentRequest request) {
        if (request == null || request.paymentReference() == null || request.paymentReference().isBlank()) {
            throw new IllegalArgumentException("Payment reference is required");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new NoSuchElementException("Payment not found: " + paymentId));
        if (payment.getStatus() != PaymentStatus.SCHEDULED) {
            throw new IllegalStateException("Only SCHEDULED payments can be recorded as paid: " + paymentId);
        }

        LocalDateTime now = LocalDateTime.now();
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaymentReference(request.paymentReference().trim());
        payment.setPaidAt(now);
        Payment saved = paymentRepository.save(payment);

        Invoice invoice = getInvoice(payment.getInvoiceId());
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setUpdatedAt(now);
        invoiceRepository.save(invoice);
        recordAudit(
                invoice.getId(),
                "PAYMENT_RECORDED",
                "Payment " + saved.getId() + " recorded with reference " + saved.getPaymentReference());

        return saved;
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

    private void recordAudit(Long invoiceId, String action, String detail) {
        if (notificationService == null) {
            return;
        }
        notificationService.recordAudit(ENTITY_TYPE_INVOICE, invoiceId, action, DEFAULT_ACTOR, detail);
    }

    private void validateApprovedVendor(Long vendorId) {
        if (vendorService == null) {
            return;
        }
        if (!vendorService.isVendorActive(vendorId)) {
            throw new IllegalStateException("Vendor must be APPROVED before capturing an invoice: " + vendorId);
        }
    }

    private void validateThreeWayMatchRequest(ThreeWayMatchRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("3-way match request is required");
        }
        if (request.goodsReceiptId() == null) {
            throw new IllegalArgumentException("Goods receipt ID is required");
        }
        if (request.poQuantity() <= 0) {
            throw new IllegalArgumentException("PO quantity must be greater than 0");
        }
        if (request.receivedQuantity() < 0) {
            throw new IllegalArgumentException("Received quantity cannot be negative");
        }
        if (request.poUnitPrice() == null || request.poUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("PO unit price must be greater than 0");
        }
    }
}
