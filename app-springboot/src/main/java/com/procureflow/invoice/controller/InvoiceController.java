package com.procureflow.invoice.controller;

import com.procureflow.invoice.Invoice;
import com.procureflow.invoice.InvoiceCaptureRequest;
import com.procureflow.invoice.InvoiceService;
import com.procureflow.invoice.InvoiceStatus;
import com.procureflow.invoice.MismatchResolutionRequest;
import com.procureflow.invoice.Payment;
import com.procureflow.invoice.RecordPaymentRequest;
import com.procureflow.invoice.SchedulePaymentRequest;
import com.procureflow.invoice.ThreeWayMatchRequest;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/invoices")
@SecurityRequirement(name = "bearerAuth")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Invoice captureInvoice(@RequestBody InvoiceCaptureRequest request) {
        return invoiceService.captureInvoice(request);
    }

    @PostMapping("/{id}/match")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Invoice performThreeWayMatch(@PathVariable Long id, @RequestBody ThreeWayMatchRequest request) {
        return invoiceService.performThreeWayMatch(id, request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN', 'MANAGER')")
    public List<Invoice> listInvoices(@RequestParam(required = false) InvoiceStatus status) {
        if (status != null) {
            return invoiceService.listInvoicesByStatus(status);
        }
        return invoiceService.listInvoices();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN', 'MANAGER')")
    public Invoice getInvoice(@PathVariable Long id) {
        return invoiceService.getInvoice(id);
    }

    @PostMapping("/{id}/resolve-mismatch")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public Invoice resolveMismatch(@PathVariable Long id, @RequestBody MismatchResolutionRequest request) {
        return invoiceService.resolveMismatch(id, request);
    }

    @PostMapping("/{id}/schedule-payment")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('MANAGER')")
    public Payment schedulePayment(@PathVariable Long id, @RequestBody SchedulePaymentRequest request) {
        return invoiceService.schedulePayment(id, request);
    }

    @GetMapping("/{id}/payment")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN', 'MANAGER')")
    public Payment getPaymentByInvoice(@PathVariable Long id) {
        return invoiceService.getPaymentByInvoice(id);
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'ADMIN', 'MANAGER')")
    public List<Payment> listPayments() {
        return invoiceService.listPayments();
    }

    @PostMapping("/payments/{paymentId}/record")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public Payment recordPayment(@PathVariable Long paymentId, @RequestBody RecordPaymentRequest request) {
        return invoiceService.recordPayment(paymentId, request);
    }
}
