package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorDelivery;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryVendorDeliveryRepository implements VendorDeliveryRepository {

    private final Map<Long, VendorDelivery> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public VendorDelivery save(VendorDelivery delivery) {
        if (delivery.getId() == null) {
            delivery.setId(idSequence.incrementAndGet());
        }
        store.put(delivery.getId(), delivery);
        return delivery;
    }

    @Override
    public Optional<VendorDelivery> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId) {
        return store.values().stream()
                .filter(delivery -> delivery.getVendorId().equals(vendorId)
                        && delivery.getPurchaseOrderId().equals(purchaseOrderId))
                .findFirst();
    }

    @Override
    public List<VendorDelivery> findAll() {
        return List.copyOf(store.values());
    }
}
