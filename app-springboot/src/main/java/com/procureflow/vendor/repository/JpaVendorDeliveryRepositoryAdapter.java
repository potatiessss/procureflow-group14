package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorDelivery;
import com.procureflow.vendor.impl.VendorDeliveryRepository;

import java.util.List;
import java.util.Optional;

public class JpaVendorDeliveryRepositoryAdapter implements VendorDeliveryRepository {

    private final VendorDeliveryJpaRepository jpaRepository;

    public JpaVendorDeliveryRepositoryAdapter(VendorDeliveryJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public VendorDelivery save(VendorDelivery delivery) {
        return jpaRepository.save(delivery);
    }

    @Override
    public Optional<VendorDelivery> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId) {
        return jpaRepository.findByVendorIdAndPurchaseOrderId(vendorId, purchaseOrderId);
    }

    @Override
    public List<VendorDelivery> findAll() {
        return jpaRepository.findAll();
    }
}
