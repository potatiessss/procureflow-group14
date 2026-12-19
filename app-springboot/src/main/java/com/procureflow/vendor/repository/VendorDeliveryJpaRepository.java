package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorDelivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VendorDeliveryJpaRepository extends JpaRepository<VendorDelivery, Long> {

    Optional<VendorDelivery> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId);
}
