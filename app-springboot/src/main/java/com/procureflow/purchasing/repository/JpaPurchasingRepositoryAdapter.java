package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.*;
import com.procureflow.purchasing.impl.PurchasingRepository;

import java.util.List;

public class JpaPurchasingRepositoryAdapter
        implements PurchasingRepository {

    private final RequisitionJpaRepository requisitionRepository;
    private final QuotationJpaRepository quotationRepository;
    private final PurchaseOrderJpaRepository orderRepository;
    private final GoodsReceiptJpaRepository receiptRepository;
    private final BudgetJpaRepository budgetRepository;

    public JpaPurchasingRepositoryAdapter(
            RequisitionJpaRepository requisitionRepository,
            QuotationJpaRepository quotationRepository,
            PurchaseOrderJpaRepository orderRepository,
            GoodsReceiptJpaRepository receiptRepository,
            BudgetJpaRepository budgetRepository) {

        this.requisitionRepository = requisitionRepository;
        this.quotationRepository = quotationRepository;
        this.orderRepository = orderRepository;
        this.receiptRepository = receiptRepository;
        this.budgetRepository = budgetRepository;
    }

    // Requisition

    @Override
    public Requisition saveRequisition(Requisition requisition) {
        return requisitionRepository.save(requisition);
    }

    @Override
    public Requisition findRequisitionById(Long id) {
        return requisitionRepository.findById(id).orElse(null);
    }

    // Quotation

    @Override
    public Quotation saveQuotation(Quotation quotation) {
        return quotationRepository.save(quotation);
    }

    @Override
    public List<Quotation> findQuotationsByRequisitionId(Long id) {
        return quotationRepository.findByRequisitionId(id);
    }

    // Purchase order

    @Override
    public PurchaseOrder savePurchaseOrder(PurchaseOrder order) {
        return orderRepository.save(order);
    }

    @Override
    public PurchaseOrder findPurchaseOrderById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

    @Override
    public PurchaseOrder findPurchaseOrderByRequisitionId(Long id) {
        return orderRepository.findByRequisitionId(id);
    }

    @Override
    public List<PurchaseOrder> findAllPurchaseOrders() {
        return orderRepository.findAll();
    }

    // Goods receipt

    @Override
    public GoodsReceipt saveGoodsReceipt(GoodsReceipt receipt) {
        return receiptRepository.save(receipt);
    }

    @Override
    public List<GoodsReceipt> findGoodsReceiptsByPurchaseOrderId(Long id) {
        return receiptRepository.findByPurchaseOrderId(id);
    }

    // Budget

    @Override
    public Budget saveBudget(Budget budget) {
        return budgetRepository.save(budget);
    }

    @Override
    public Budget findBudgetByDepartment(String department) {
        return budgetRepository.findById(department).orElse(null);
    }
}