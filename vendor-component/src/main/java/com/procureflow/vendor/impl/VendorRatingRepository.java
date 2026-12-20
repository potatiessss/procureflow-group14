package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorRating;

import java.util.List;
import java.util.Optional;

public interface VendorRatingRepository {

    VendorRating save(VendorRating rating);

    Optional<VendorRating> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId);

    List<VendorRating> findAll();
}
