package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorDelivery;

import java.util.List;
import java.util.Optional;

public interface VendorDeliveryRepository {

    VendorDelivery save(VendorDelivery delivery);

    Optional<VendorDelivery> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId);

    List<VendorDelivery> findAll();
}
