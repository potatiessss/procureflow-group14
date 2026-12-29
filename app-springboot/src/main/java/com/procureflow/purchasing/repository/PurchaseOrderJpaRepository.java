package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderJpaRepository
        extends JpaRepository<PurchaseOrder, Long> {

    PurchaseOrder findByRequisitionId(Long requisitionId);
}