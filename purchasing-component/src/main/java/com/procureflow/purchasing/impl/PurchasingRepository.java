package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;

import java.util.List;

public interface PurchasingRepository {

    // Requisition
    Requisition saveRequisition(Requisition requisition);

    Requisition findRequisitionById(Long id);

    // Quotation
    Quotation saveQuotation(Quotation quotation);

    List<Quotation> findQuotationsByRequisitionId(Long requisitionId);

    // Purchase order
    PurchaseOrder savePurchaseOrder(PurchaseOrder order);

    PurchaseOrder findPurchaseOrderById(Long id);

    PurchaseOrder findPurchaseOrderByRequisitionId(Long requisitionId);

    List<PurchaseOrder> findAllPurchaseOrders();

    // Goods receipt
    GoodsReceipt saveGoodsReceipt(GoodsReceipt receipt);

    List<GoodsReceipt> findGoodsReceiptsByPurchaseOrderId(Long purchaseOrderId);

    // Budget
    Budget saveBudget(Budget budget);

    Budget findBudgetByDepartment(String department);
}