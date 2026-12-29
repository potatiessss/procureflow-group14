package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorRating;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VendorRatingJpaRepository extends JpaRepository<VendorRating, Long> {

    Optional<VendorRating> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId);
}
