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
import com.procureflow.invoice.impl.InMemoryInvoiceRepository;
import com.procureflow.invoice.impl.InMemoryPaymentRepository;
import com.procureflow.invoice.impl.InvoiceServiceImpl;
import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;

import java.util.List;

@Component(service = InvoiceService.class)
public class InvoiceServiceComponent implements InvoiceService {

    @Reference(cardinality = ReferenceCardinality.OPTIONAL)
    private volatile VendorService vendorService;

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile NotificationService notificationService;

    private final NotificationService dynamicNotificationService = new NotificationService() {
        @Override
        public void sendAlert(String eventType, String recipientRole, String message) {
            NotificationService target = notificationService;
            if (target != null) {
                target.sendAlert(eventType, recipientRole, message);
            }
        }

        @Override
        public void recordAudit(String entityType, Long entityId, String action, String actor, String detail) {
            NotificationService target = notificationService;
            if (target != null) {
                target.recordAudit(entityType, entityId, action, actor, detail);
            }
        }

        @Override
        public List<AuditEntry> getAuditTrail(String entityType, Long entityId) {
            NotificationService target = notificationService;
            if (target != null) {
                return target.getAuditTrail(entityType, entityId);
            }
            return List.of();
        }
    };

    private InvoiceServiceImpl delegate;

    @Activate
    protected void activate() {
        this.delegate = new InvoiceServiceImpl(
                new InMemoryInvoiceRepository(),
                new InMemoryPaymentRepository(),
                vendorService,
                dynamicNotificationService);
    }

    @Override
    public Invoice captureInvoice(InvoiceCaptureRequest request) {
        return delegate.captureInvoice(request);
    }

    @Override
    public Invoice performThreeWayMatch(Long invoiceId, ThreeWayMatchRequest request) {
        return delegate.performThreeWayMatch(invoiceId, request);
    }

    @Override
    public Invoice getInvoice(Long id) {
        return delegate.getInvoice(id);
    }

    @Override
    public List<Invoice> listInvoices() {
        return delegate.listInvoices();
    }

    @Override
    public List<Invoice> listInvoicesByStatus(InvoiceStatus status) {
        return delegate.listInvoicesByStatus(status);
    }

    @Override
    public Invoice resolveMismatch(Long invoiceId, MismatchResolutionRequest request) {
        return delegate.resolveMismatch(invoiceId, request);
    }

    @Override
    public Payment schedulePayment(Long invoiceId, SchedulePaymentRequest request) {
        return delegate.schedulePayment(invoiceId, request);
    }

    @Override
    public Payment getPaymentByInvoice(Long invoiceId) {
        return delegate.getPaymentByInvoice(invoiceId);
    }

    @Override
    public List<Payment> listPayments() {
        return delegate.listPayments();
    }

    @Override
    public Payment recordPayment(Long paymentId, RecordPaymentRequest request) {
        return delegate.recordPayment(paymentId, request);
    }
}
