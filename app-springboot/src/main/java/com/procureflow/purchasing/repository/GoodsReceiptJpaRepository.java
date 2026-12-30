package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.GoodsReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GoodsReceiptJpaRepository
        extends JpaRepository<GoodsReceipt, Long> {

    List<GoodsReceipt> findByPurchaseOrderId(Long purchaseOrderId);
}