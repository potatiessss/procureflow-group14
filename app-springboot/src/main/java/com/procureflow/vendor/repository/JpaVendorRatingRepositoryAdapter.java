package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.impl.VendorRatingRepository;

import java.util.List;
import java.util.Optional;

public class JpaVendorRatingRepositoryAdapter implements VendorRatingRepository {

    private final VendorRatingJpaRepository jpaRepository;

    public JpaVendorRatingRepositoryAdapter(VendorRatingJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VendorRating save(VendorRating rating) {
        return jpaRepository.save(rating);
    }

    @Override
    public Optional<VendorRating> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId) {
        return jpaRepository.findByVendorIdAndPurchaseOrderId(vendorId, purchaseOrderId);
    }

    @Override
    public List<VendorRating> findAll() {
        return jpaRepository.findAll();
    }
}
