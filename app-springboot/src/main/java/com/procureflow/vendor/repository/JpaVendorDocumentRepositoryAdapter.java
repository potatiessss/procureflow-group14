package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.impl.VendorDocumentRepository;

import java.util.List;

public class JpaVendorDocumentRepositoryAdapter implements VendorDocumentRepository {

    private final VendorDocumentJpaRepository jpaRepository;

    public JpaVendorDocumentRepositoryAdapter(VendorDocumentJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VendorDocument save(VendorDocument document) {
        return jpaRepository.save(document);
    }

    @Override
    public List<VendorDocument> findByVendorId(Long vendorId) {
        return jpaRepository.findByVendorId(vendorId);
    }
}
