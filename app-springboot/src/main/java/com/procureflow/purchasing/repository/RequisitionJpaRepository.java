package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.Requisition;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RequisitionJpaRepository
        extends JpaRepository<Requisition, Long> {
}