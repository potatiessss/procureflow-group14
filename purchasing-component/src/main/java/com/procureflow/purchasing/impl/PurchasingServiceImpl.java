package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PurchasingServiceImpl implements PurchasingService {

    private final PurchasingRepository repository;
    private final VendorService vendorService;

    public PurchasingServiceImpl(PurchasingRepository repository,
                                 VendorService vendorService) {
        this.repository = repository;
        this.vendorService = vendorService;
    }

    @Override
    public Budget createBudget(String department, BigDecimal totalBudget) {

        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department is required");
        }

        if (totalBudget == null || totalBudget.signum() <= 0) {
            throw new IllegalArgumentException("Budget must be positive");
        }

        if (repository.findBudgetByDepartment(department) != null) {
            throw new IllegalArgumentException("Budget already exists");
        }

        Budget budget = new Budget();
        budget.setDepartment(department);
        budget.setTotalBudget(totalBudget);
        budget.setAvailableBudget(totalBudget);

        return repository.saveBudget(budget);
    }

    @Override
    public Budget getBudget(String department) {

        Budget budget = repository.findBudgetByDepartment(department);

        if (budget == null) {
            throw new IllegalArgumentException("Budget not found");
        }

        return budget;
    }

    // UC2.1 - Submit purchase requisition
    @Override
    public Requisition submitRequisition(
            Long employeeId,
            String department,
            String itemName,
            int quantity,
            BigDecimal estimatedUnitPrice) {

        if (employeeId == null || employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee ID");
        }

        if (itemName == null || itemName.isBlank()) {
            throw new IllegalArgumentException("Item name is required");
        }

        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        if (estimatedUnitPrice == null || estimatedUnitPrice.signum() <= 0) {
            throw new IllegalArgumentException("Invalid price");
        }

        Budget budget = getBudget(department);

        BigDecimal total = estimatedUnitPrice.multiply(
                BigDecimal.valueOf(quantity));

        if (total.compareTo(budget.getAvailableBudget()) > 0) {
            throw new IllegalArgumentException("Insufficient budget");
        }

        Requisition requisition = new Requisition();

        requisition.setEmployeeId(employeeId);
        requisition.setDepartment(department);
        requisition.setItemName(itemName);
        requisition.setQuantity(quantity);
        requisition.setEstimatedUnitPrice(estimatedUnitPrice);
        requisition.setStatus("PENDING");

        return repository.saveRequisition(requisition);
    }

    // UC2.2 - Compare three vendor quotations
    @Override
    public Quotation compareQuotations(
            Long requisitionId,
            List<Quotation> quotations) {

        Requisition requisition = getRequisition(requisitionId);

        if (!"PENDING".equals(requisition.getStatus())) {
            throw new IllegalArgumentException(
                    "Requisition is not pending");
        }

        if (quotations == null || quotations.size() != 3) {
            throw new IllegalArgumentException(
                    "Exactly three quotations are required");
        }

        // UC2.2 uses Module 1's public service to fetch approved vendors once.
        Set<Long> approvedVendorIds = new HashSet<>();
        for (VendorResponse vendor : vendorService.listApprovedVendors()) {
            if (vendor != null && vendor.status() == VendorStatus.APPROVED) {
                approvedVendorIds.add(vendor.id());
            }
        }

        // Validate the entire batch before saving any quotation.
        Set<Long> submittedVendorIds = new HashSet<>();
        for (Quotation quotation : quotations) {

            if (quotation == null || quotation.getVendorId() == null) {
                throw new IllegalArgumentException("Vendor is required");
            }

            if (quotation.getUnitPrice() == null ||
                    quotation.getUnitPrice().signum() <= 0) {
                throw new IllegalArgumentException("Invalid quotation price");
            }

            if (!approvedVendorIds.contains(quotation.getVendorId())) {
                throw new IllegalArgumentException(
                        "Vendor must be approved");
            }

            if (!submittedVendorIds.add(quotation.getVendorId())) {
                throw new IllegalArgumentException(
                        "Vendors must be different");
            }
        }

        Quotation bestQuotation = null;

        // Save quotations and find the lowest price
        for (Quotation quotation : quotations) {

            Quotation saved = new Quotation();
            saved.setRequisitionId(requisitionId);
            saved.setVendorId(quotation.getVendorId());
            saved.setUnitPrice(quotation.getUnitPrice());

            saved = repository.saveQuotation(saved);

            if (bestQuotation == null ||
                    saved.getUnitPrice().compareTo(
                            bestQuotation.getUnitPrice()) < 0) {
                bestQuotation = saved;
            }
        }

        requisition.setStatus("QUOTED");
        repository.saveRequisition(requisition);

        return bestQuotation;
    }

    // UC2.3 - Approve a quoted requisition and generate its purchase order.
    @Override
    public PurchaseOrder approveRequisition(Long requisitionId) {
        return processPurchaseOrder(requisitionId, true);
    }

    // Generate an order for a requisition that was already approved.
    @Override
    public PurchaseOrder generatePurchaseOrder(Long requisitionId) {
        return processPurchaseOrder(requisitionId, false);
    }

    private PurchaseOrder processPurchaseOrder(
            Long requisitionId, boolean approveNow) {

        Requisition requisition = getRequisition(requisitionId);

        if (approveNow && !"QUOTED".equals(requisition.getStatus())) {
            throw new IllegalArgumentException(
                    "Requisition must have quotations first");
        }

        PurchaseOrder existingOrder =
                repository.findPurchaseOrderByRequisitionId(requisitionId);

        if (existingOrder != null) {
            return existingOrder;
        }

        if (!approveNow && !"APPROVED".equals(requisition.getStatus())) {
            throw new IllegalArgumentException(
                    "Requisition is not approved");
        }

        List<Quotation> quotations =
                repository.findQuotationsByRequisitionId(requisitionId);

        if (quotations.size() != 3) {
            throw new IllegalArgumentException(
                    "Three quotations are required");
        }

        Quotation bestQuotation = quotations.get(0);

        for (Quotation quotation : quotations) {
            if (quotation.getUnitPrice().compareTo(
                    bestQuotation.getUnitPrice()) < 0) {
                bestQuotation = quotation;
            }
        }

        // Recheck the selected vendor in case approval changed after quotation.
        VendorResponse vendor = vendorService.getVendor(
                bestQuotation.getVendorId());

        if (vendor == null ||
                vendor.status() != VendorStatus.APPROVED) {
            throw new IllegalArgumentException(
                    "Selected vendor is not approved");
        }

        BigDecimal total = bestQuotation.getUnitPrice().multiply(
                BigDecimal.valueOf(requisition.getQuantity()));

        Budget budget = getBudget(requisition.getDepartment());

        if (total.compareTo(budget.getAvailableBudget()) > 0) {
            throw new IllegalArgumentException("Insufficient budget");
        }

        // Keep the requisition QUOTED if vendor or budget validation fails.
        if (approveNow) {
            requisition.setStatus("APPROVED");
            repository.saveRequisition(requisition);
        }

        PurchaseOrder order = new PurchaseOrder();

        order.setRequisitionId(requisitionId);
        order.setVendorId(bestQuotation.getVendorId());
        order.setItemName(requisition.getItemName());
        order.setQuantity(requisition.getQuantity());
        order.setReceivedQuantity(0);
        order.setTotalAmount(total);
        order.setStatus("ORDERED");

        budget.setAvailableBudget(
                budget.getAvailableBudget().subtract(total));

        repository.saveBudget(budget);

        requisition.setStatus("ORDERED");
        repository.saveRequisition(requisition);

        return repository.savePurchaseOrder(order);
    }

    // UC2.4 - Record goods received
    @Override
    public GoodsReceipt recordGoodsReceived(
            Long purchaseOrderId, int receivedQuantity) {

        PurchaseOrder order = getPurchaseOrder(purchaseOrderId);

        if (!"ORDERED".equals(order.getStatus()) &&
                !"PARTIALLY_RECEIVED".equals(order.getStatus())) {
            throw new IllegalArgumentException(
                    "Order cannot receive goods");
        }

        if (receivedQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be positive");
        }

        int remaining = order.getQuantity()
                - order.getReceivedQuantity();

        if (receivedQuantity > remaining) {
            throw new IllegalArgumentException(
                    "Received quantity exceeds remaining quantity");
        }

        GoodsReceipt receipt = new GoodsReceipt();

        receipt.setPurchaseOrderId(purchaseOrderId);
        receipt.setReceivedQuantity(receivedQuantity);
        receipt.setReceivedDate(LocalDate.now());

        int totalReceived = order.getReceivedQuantity()
                + receivedQuantity;

        order.setReceivedQuantity(totalReceived);

        if (totalReceived == order.getQuantity()) {
            order.setStatus("RECEIVED");
        } else {
            order.setStatus("PARTIALLY_RECEIVED");
        }

        repository.savePurchaseOrder(order);

        return repository.saveGoodsReceipt(receipt);
    }

    // UC2.5 - Cancel purchase order
    @Override
    public PurchaseOrder cancelPurchaseOrder(Long purchaseOrderId) {

        PurchaseOrder order = getPurchaseOrder(purchaseOrderId);

        if (!"ORDERED".equals(order.getStatus())) {
            throw new IllegalArgumentException(
                    "Order cannot be cancelled");
        }

        if (order.getReceivedQuantity() > 0) {
            throw new IllegalArgumentException(
                    "Goods have already been received");
        }

        Requisition requisition = getRequisition(
                order.getRequisitionId());

        Budget budget = getBudget(requisition.getDepartment());

        BigDecimal newBudget = budget.getAvailableBudget()
                .add(order.getTotalAmount());

        budget.setAvailableBudget(newBudget);
        repository.saveBudget(budget);

        requisition.setStatus("CANCELLED");
        repository.saveRequisition(requisition);

        order.setStatus("CANCELLED");

        return repository.savePurchaseOrder(order);
    }

    @Override
    public Requisition getRequisition(Long requisitionId) {

        Requisition requisition =
                repository.findRequisitionById(requisitionId);

        if (requisition == null) {
            throw new IllegalArgumentException(
                    "Requisition not found");
        }

        return requisition;
    }

    @Override
    public PurchaseOrder getPurchaseOrder(Long purchaseOrderId) {

        PurchaseOrder order =
                repository.findPurchaseOrderById(purchaseOrderId);

        if (order == null) {
            throw new IllegalArgumentException(
                    "Purchase order not found");
        }

        return order;
    }

    @Override
    public List<GoodsReceipt> getGoodsReceipts(Long purchaseOrderId) {

        getPurchaseOrder(purchaseOrderId);

        return repository.findGoodsReceiptsByPurchaseOrderId(
                purchaseOrderId);
    }

    @Override
    public List<PurchaseOrder> getAllPurchaseOrders() {

        return repository.findAllPurchaseOrders();
    }

    @Override
    public void closePurchaseOrder(Long purchaseOrderId) {

        PurchaseOrder order = getPurchaseOrder(purchaseOrderId);

        if (!"RECEIVED".equals(order.getStatus())) {
            throw new IllegalArgumentException(
                    "All goods must be received first");
        }

        order.setStatus("CLOSED");
        repository.savePurchaseOrder(order);
    }
}
