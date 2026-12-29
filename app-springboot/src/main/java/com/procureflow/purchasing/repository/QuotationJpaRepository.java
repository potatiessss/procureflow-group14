package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.Quotation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuotationJpaRepository
        extends JpaRepository<Quotation, Long> {

    List<Quotation> findByRequisitionId(Long requisitionId);
}