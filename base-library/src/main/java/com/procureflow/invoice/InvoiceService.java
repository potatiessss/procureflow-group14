package com.procureflow.invoice;

import java.util.List;

/**
 * Module 3 (Invoice Matching & Payment) business contract. Implemented once in
 * invoice-component and wired by both app-springboot and app-osgi.
 */
public interface InvoiceService {

    /** UC-C1: Capture and validate a vendor invoice. */
    Invoice captureInvoice(InvoiceCaptureRequest request);

    /** UC-C2: Perform 3-way match (PO, goods receipt, invoice) and flag mismatches. */
    Invoice performThreeWayMatch(Long invoiceId, ThreeWayMatchRequest request);

    /** UC-C3: View a single invoice by ID. */
    Invoice getInvoice(Long id);

    /** UC-C3: View all invoices. */
    List<Invoice> listInvoices();

    /** UC-C3: View invoices filtered by lifecycle status. */
    List<Invoice> listInvoicesByStatus(InvoiceStatus status);

    /** UC-C4: Resolve a flagged mismatch by overriding for payment or rejecting. */
    Invoice resolveMismatch(Long invoiceId, MismatchResolutionRequest request);

    /** UC-C5: Verify match status and schedule payment by due date. */
    Payment schedulePayment(Long invoiceId, SchedulePaymentRequest request);

    /** UC-C5: Look up the payment associated with an invoice. */
    Payment getPaymentByInvoice(Long invoiceId);

    /** UC-C5: List all scheduled and completed payments. */
    List<Payment> listPayments();

    /** UC-C6: Record completed payment, close purchase order, and log audit trail. */
    Payment recordPayment(Long paymentId, RecordPaymentRequest request);
}
