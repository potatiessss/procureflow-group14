package com.procureflow.vendor.osgi;

import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorDelivery;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.impl.InMemoryVendorDeliveryRepository;
import com.procureflow.vendor.impl.InMemoryVendorDocumentRepository;
import com.procureflow.vendor.impl.InMemoryVendorInvoiceMismatchRepository;
import com.procureflow.vendor.impl.InMemoryVendorRatingRepository;
import com.procureflow.vendor.impl.InMemoryVendorRepository;
import com.procureflow.vendor.impl.VendorDocumentVerifier;
import com.procureflow.vendor.impl.VendorServiceImpl;
import com.procureflow.workflow.WorkflowService;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;

import java.time.LocalDate;
import java.util.List;

/**
 * OSGi-only wiring. Felix's Declarative Services runtime instantiates this
 * and publishes it as a {@link VendorService} in the service registry; it
 * is never seen by Spring. Delegates every call to the plain implementation,
 * backed by in-memory repositories.
 *
 * WorkflowService and NotificationService are OPTIONAL/DYNAMIC: this bundle
 * runs standalone even if Modules 4/5 are not installed, and automatically
 * picks up the real services once those bundles start (see
 * OptionalWorkflowService/OptionalNotificationService).
 */
@Component(service = VendorService.class)
public class VendorServiceComponent implements VendorService {

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile WorkflowService workflowService;

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile NotificationService notificationService;

    private VendorServiceImpl delegate;

    @Activate
    protected void activate() {
        this.delegate = new VendorServiceImpl(
                new InMemoryVendorRepository(),
                new InMemoryVendorDocumentRepository(),
                new InMemoryVendorRatingRepository(),
                new InMemoryVendorDeliveryRepository(),
                new InMemoryVendorInvoiceMismatchRepository(),
                new OptionalWorkflowService(() -> workflowService),
                new OptionalNotificationService(() -> notificationService),
                new VendorDocumentVerifier());
    }

    @Override
    public VendorResponse registerVendor(VendorRequest request, List<VendorDocument> documents, String officer) {
        return delegate.registerVendor(request, documents, officer);
    }

    @Override
    public VendorResponse approveVendor(Long id, String manager) {
        return delegate.approveVendor(id, manager);
    }

    @Override
    public VendorResponse rejectVendor(Long id, String manager, String reason) {
        return delegate.rejectVendor(id, manager, reason);
    }

    @Override
    public VendorRating rateVendor(Long vendorId, Long purchaseOrderId, int score, String comment, String officer) {
        return delegate.rateVendor(vendorId, purchaseOrderId, score, comment, officer);
    }

    @Override
    public VendorResponse suspendVendor(Long id, String admin, String reason, LocalDate endDate) {
        return delegate.suspendVendor(id, admin, reason, endDate);
    }

    @Override
    public VendorResponse blacklistVendor(Long id, String admin, String reason) {
        return delegate.blacklistVendor(id, admin, reason);
    }

    @Override
    public VendorResponse reactivateVendor(Long id, String actor) {
        return delegate.reactivateVendor(id, actor);
    }

    @Override
    public void reactivateExpiredSuspensions(LocalDate today) {
        delegate.reactivateExpiredSuspensions(today);
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long vendorIdOrNull, LocalDate from, LocalDate to) {
        return delegate.getPerformanceReport(vendorIdOrNull, from, to);
    }

    @Override
    public VendorResponse getVendor(Long id) {
        return delegate.getVendor(id);
    }

    @Override
    public List<VendorResponse> listVendors() {
        return delegate.listVendors();
    }

    @Override
    public List<VendorResponse> listApprovedVendors() {
        return delegate.listApprovedVendors();
    }

    @Override
    public boolean isVendorActive(Long id) {
        return delegate.isVendorActive(id);
    }

    @Override
    public void recordDelivery(Long vendorId, Long purchaseOrderId, LocalDate expectedDate, LocalDate receivedDate) {
        delegate.recordDelivery(vendorId, purchaseOrderId, expectedDate, receivedDate);
    }

    @Override
    public void recordInvoiceMismatch(Long vendorId, Long invoiceId, String reason) {
        delegate.recordInvoiceMismatch(vendorId, invoiceId, reason);
    }
}
