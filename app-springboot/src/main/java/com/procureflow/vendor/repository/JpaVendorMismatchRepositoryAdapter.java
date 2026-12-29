package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorInvoiceMismatch;
import com.procureflow.vendor.impl.VendorInvoiceMismatchRepository;

import java.util.List;

public class JpaVendorMismatchRepositoryAdapter implements VendorInvoiceMismatchRepository {

    private final VendorMismatchJpaRepository jpaRepository;

    public JpaVendorMismatchRepositoryAdapter(VendorMismatchJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VendorInvoiceMismatch save(VendorInvoiceMismatch mismatch) {
        return jpaRepository.save(mismatch);
    }

    @Override
    public List<VendorInvoiceMismatch> findAll() {
        return jpaRepository.findAll();
    }
}
