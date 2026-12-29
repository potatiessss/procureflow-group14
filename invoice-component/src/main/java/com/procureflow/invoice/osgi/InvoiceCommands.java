package com.procureflow.invoice.osgi;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceService;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MismatchResolutionRequest;
import com.procureflow.invoice.Payment;
import com.procureflow.invoice.RecordPaymentRequest;
import com.procureflow.invoice.SchedulePaymentRequest;
import com.procureflow.invoice.ThreeWayMatchRequest;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Gogo shell commands for Module 3, for example invoice:list.
 * Gogo finds them through the osgi.command properties:
 * the scope is the word before the colon and each function is a method of this class.
 */
@Component(service = InvoiceCommands.class, property = {
        "osgi.command.scope=invoice",
        "osgi.command.function=capture",
        "osgi.command.function=match",
        "osgi.command.function=resolve",
        "osgi.command.function=schedule",
        "osgi.command.function=pay",
        "osgi.command.function=get",
        "osgi.command.function=list",
        "osgi.command.function=status",
        "osgi.command.function=payment",
        "osgi.command.function=payments"
})
public class InvoiceCommands {

    @Reference
    private InvoiceService invoiceService;

    // invoice:capture <invoiceNumber> <vendorId> <poId> <qty> <unitPrice> <invoiceDate> <dueDate>
    public void capture(
            String invoiceNumber,
            long vendorId,
            long purchaseOrderId,
            int quantity,
            String unitPrice,
            String invoiceDate,
            String dueDate) {
        Invoice invoice = invoiceService.captureInvoice(new InvoiceCaptureRequest(
                invoiceNumber,
                vendorId,
                purchaseOrderId,
                quantity,
                new BigDecimal(unitPrice),
                LocalDate.parse(invoiceDate),
                LocalDate.parse(dueDate)));
        System.out.println("Captured invoice #" + invoice.getId()
                + " (" + invoice.getInvoiceNumber() + ") total=" + invoice.getTotalAmount()
                + " status=" + invoice.getStatus());
    }

    // invoice:match <invoiceId> <goodsReceiptId> <poQty> <poUnitPrice> <receivedQty>
    public void match(long invoiceId, long goodsReceiptId, int poQuantity, String poUnitPrice, int receivedQuantity) {
        Invoice invoice = invoiceService.performThreeWayMatch(
                invoiceId,
                new ThreeWayMatchRequest(goodsReceiptId, poQuantity, new BigDecimal(poUnitPrice), receivedQuantity));
        System.out.println("Invoice #" + invoice.getId()
                + " status=" + invoice.getStatus()
                + " match=" + invoice.getMatchStatus()
                + (invoice.getMismatchReason() != null ? " reason=" + invoice.getMismatchReason() : ""));
    }

    // invoice:resolve <invoiceId> <true|false> <notes...>
    public void resolve(long invoiceId, boolean approveOverride, String... notes) {
        Invoice invoice = invoiceService.resolveMismatch(
                invoiceId,
                new MismatchResolutionRequest(approveOverride, String.join(" ", notes)));
        System.out.println("Invoice #" + invoice.getId()
                + " resolved: status=" + invoice.getStatus()
                + " match=" + invoice.getMatchStatus());
    }

    // invoice:schedule <invoiceId> <scheduledDate> <paymentMethod>
    public void schedule(long invoiceId, String scheduledDate, String paymentMethod) {
        Payment payment = invoiceService.schedulePayment(
                invoiceId,
                new SchedulePaymentRequest(LocalDate.parse(scheduledDate), paymentMethod));
        System.out.println("Scheduled payment #" + payment.getId()
                + " for invoice #" + payment.getInvoiceId()
                + " amount=" + payment.getAmount()
                + " date=" + payment.getScheduledDate()
                + " status=" + payment.getStatus());
    }

    // invoice:pay <paymentId> <paymentReference>
    public void pay(long paymentId, String paymentReference) {
        Payment payment = invoiceService.recordPayment(paymentId, new RecordPaymentRequest(paymentReference));
        System.out.println("Recorded payment #" + payment.getId()
                + " for invoice #" + payment.getInvoiceId()
                + " ref=" + payment.getPaymentReference()
                + " status=" + payment.getStatus());
    }

    // invoice:get <invoiceId>
    public void get(long invoiceId) {
        printInvoice(invoiceService.getInvoice(invoiceId));
    }

    // invoice:list
    public void list() {
        List<Invoice> invoices = invoiceService.listInvoices();
        if (invoices.isEmpty()) {
            System.out.println("No invoices found");
            return;
        }
        invoices.forEach(this::printInvoice);
    }

    // invoice:status <CAPTURED|MATCHED|MISMATCH_FLAGGED|REJECTED|PAYMENT_SCHEDULED|PAID>
    public void status(String invoiceStatus) {
        List<Invoice> invoices = invoiceService.listInvoicesByStatus(InvoiceStatus.valueOf(invoiceStatus.toUpperCase()));
        if (invoices.isEmpty()) {
            System.out.println("No invoices with status " + invoiceStatus.toUpperCase());
            return;
        }
        invoices.forEach(this::printInvoice);
    }

    // invoice:payment <invoiceId>
    public void payment(long invoiceId) {
        printPayment(invoiceService.getPaymentByInvoice(invoiceId));
    }

    // invoice:payments
    public void payments() {
        List<Payment> payments = invoiceService.listPayments();
        if (payments.isEmpty()) {
            System.out.println("No payments found");
            return;
        }
        payments.forEach(this::printPayment);
    }

    private void printInvoice(Invoice invoice) {
        System.out.printf("#%d  %-12s  vendor=%d  po=%d  total=%s  status=%-17s  match=%s%n",
                invoice.getId(), invoice.getInvoiceNumber(), invoice.getVendorId(),
                invoice.getPurchaseOrderId(), invoice.getTotalAmount(),
                invoice.getStatus(), invoice.getMatchStatus());
    }

    private void printPayment(Payment payment) {
        System.out.printf("#%d  invoice=%d  amount=%s  date=%s  method=%-13s  status=%-9s  ref=%s%n",
                payment.getId(), payment.getInvoiceId(), payment.getAmount(),
                payment.getScheduledDate(), payment.getPaymentMethod(),
                payment.getStatus(), payment.getPaymentReference() != null ? payment.getPaymentReference() : "-");
    }
}
