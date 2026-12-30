package com.procureflow.purchasing.osgi;

import com.procureflow.notification.NotificationService;
import com.procureflow.purchasing.*;
import com.procureflow.purchasing.impl.InMemoryPurchasingRepository;
import com.procureflow.purchasing.impl.PurchasingServiceImpl;
import com.procureflow.purchasing.impl.PurchasingWorkflow;
import com.procureflow.vendor.VendorService;
import com.procureflow.workflow.WorkflowService;
import org.osgi.service.component.annotations.*;

import java.math.BigDecimal;
import java.util.List;

@Component(service = PurchasingService.class, immediate = true)
public class PurchasingServiceComponent implements PurchasingService {

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile VendorService vendorService;

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile WorkflowService workflowService;

    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    private volatile NotificationService notificationService;

    private PurchasingService delegate;

    @Activate
    protected void activate() {
        delegate = new PurchasingServiceImpl(
                new InMemoryPurchasingRepository(),
                () -> vendorService, this::currentWorkflow, () -> "osgi-console");
        delegate.createBudget("IT", new BigDecimal("10000.00"));
    }

    private PurchasingWorkflow currentWorkflow() {
        WorkflowService workflow = workflowService;
        NotificationService notifications = notificationService;
        if (workflow == null || notifications == null) {
            throw new IllegalStateException(
                    "WorkflowService and NotificationService must be available for this operation");
        }
        return new PurchasingWorkflow(workflow, notifications);
    }

    @Override
    public Budget createBudget(String department, BigDecimal amount) {
        return delegate.createBudget(department, amount);
    }

    @Override
    public Budget getBudget(String department) {
        return delegate.getBudget(department);
    }

    @Override
    public Requisition submitRequisition(Long employeeId, String department,
            String itemName, int quantity, BigDecimal estimatedUnitPrice) {
        return delegate.submitRequisition(employeeId, department, itemName,
                quantity, estimatedUnitPrice);
    }

    @Override
    public Quotation compareQuotations(Long id, List<Quotation> quotations) {
        return delegate.compareQuotations(id, quotations);
    }

    @Override
    public PurchaseOrder approveRequisition(Long id) {
        return delegate.approveRequisition(id);
    }

    @Override
    public PurchaseOrder generatePurchaseOrder(Long id) {
        return delegate.generatePurchaseOrder(id);
    }

    @Override
    public GoodsReceipt recordGoodsReceived(Long id, int receivedQuantity) {
        return delegate.recordGoodsReceived(id, receivedQuantity);
    }

    @Override
    public PurchaseOrder cancelPurchaseOrder(Long id) {
        return delegate.cancelPurchaseOrder(id);
    }

    @Override
    public Requisition getRequisition(Long id) {
        return delegate.getRequisition(id);
    }

    @Override
    public PurchaseOrder getPurchaseOrder(Long id) {
        return delegate.getPurchaseOrder(id);
    }

    @Override
    public List<GoodsReceipt> getGoodsReceipts(Long id) {
        return delegate.getGoodsReceipts(id);
    }

    @Override
    public List<PurchaseOrder> getAllPurchaseOrders() {
        return delegate.getAllPurchaseOrders();
    }

    @Override
    public void closePurchaseOrder(Long id) {
        delegate.closePurchaseOrder(id);
    }
}
