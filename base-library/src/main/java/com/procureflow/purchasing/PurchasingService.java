package com.procureflow.purchasing;

import java.math.BigDecimal;
import java.util.List;

public interface PurchasingService {

    Requisition submitRequisition(
            Long employeeId,
            String department,
            String itemName,
            int quantity,
            BigDecimal estimatedUnitPrice);

    Quotation compareQuotations(
            Long requisitionId,
            List<Quotation> quotations);

    PurchaseOrder generatePurchaseOrder(Long requisitionId);

    GoodsReceipt recordGoodsReceived(
            Long purchaseOrderId,
            int receivedQuantity);

    PurchaseOrder cancelPurchaseOrder(Long purchaseOrderId);

    Requisition getRequisition(Long requisitionId);

    PurchaseOrder getPurchaseOrder(Long purchaseOrderId);

    List<GoodsReceipt> getGoodsReceipts(Long purchaseOrderId);

    List<PurchaseOrder> getAllPurchaseOrders();

    void closePurchaseOrder(Long purchaseOrderId);
}
