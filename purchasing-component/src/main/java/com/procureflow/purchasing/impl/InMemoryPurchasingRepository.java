package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InMemoryPurchasingRepository
        implements PurchasingRepository {

    private final Map<Long, Requisition> requisitions = new LinkedHashMap<>();
    private final Map<Long, Quotation> quotations = new LinkedHashMap<>();
    private final Map<Long, PurchaseOrder> orders = new LinkedHashMap<>();
    private final Map<Long, GoodsReceipt> receipts = new LinkedHashMap<>();
    private final Map<String, Budget> budgets = new LinkedHashMap<>();

    private long requisitionId = 1;
    private long quotationId = 1;
    private long orderId = 1;
    private long receiptId = 1;

    // Requisition

    @Override
    public Requisition saveRequisition(Requisition requisition) {
        if (requisition.getId() == null) {
            requisition.setId(requisitionId++);
        }

        requisitions.put(requisition.getId(), requisition);
        return requisition;
    }

    @Override
    public Requisition findRequisitionById(Long id) {
        return requisitions.get(id);
    }

    // Quotation

    @Override
    public Quotation saveQuotation(Quotation quotation) {
        if (quotation.getId() == null) {
            quotation.setId(quotationId++);
        }

        quotations.put(quotation.getId(), quotation);
        return quotation;
    }

    @Override
    public List<Quotation> findQuotationsByRequisitionId(Long id) {
        List<Quotation> result = new ArrayList<>();

        for (Quotation quotation : quotations.values()) {
            if (id.equals(quotation.getRequisitionId())) {
                result.add(quotation);
            }
        }

        return result;
    }

    // Purchase order

    @Override
    public PurchaseOrder savePurchaseOrder(PurchaseOrder order) {
        if (order.getId() == null) {
            order.setId(orderId++);
        }

        orders.put(order.getId(), order);
        return order;
    }

    @Override
    public PurchaseOrder findPurchaseOrderById(Long id) {
        return orders.get(id);
    }

    @Override
    public PurchaseOrder findPurchaseOrderByRequisitionId(Long id) {
        for (PurchaseOrder order : orders.values()) {
            if (id.equals(order.getRequisitionId())) {
                return order;
            }
        }

        return null;
    }

    @Override
    public List<PurchaseOrder> findAllPurchaseOrders() {
        return new ArrayList<>(orders.values());
    }

    // Goods receipt

    @Override
    public GoodsReceipt saveGoodsReceipt(GoodsReceipt receipt) {
        if (receipt.getId() == null) {
            receipt.setId(receiptId++);
        }

        receipts.put(receipt.getId(), receipt);
        return receipt;
    }

    @Override
    public List<GoodsReceipt> findGoodsReceiptsByPurchaseOrderId(Long id) {
        List<GoodsReceipt> result = new ArrayList<>();

        for (GoodsReceipt receipt : receipts.values()) {
            if (id.equals(receipt.getPurchaseOrderId())) {
                result.add(receipt);
            }
        }

        return result;
    }

    // Budget

    @Override
    public Budget saveBudget(Budget budget) {
        budgets.put(budget.getDepartment(), budget);
        return budget;
    }

    @Override
    public Budget findBudgetByDepartment(String department) {
        return budgets.get(department);
    }
}