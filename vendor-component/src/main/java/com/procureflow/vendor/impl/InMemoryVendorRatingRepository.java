package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorRating;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryVendorRatingRepository implements VendorRatingRepository {

    private final Map<Long, VendorRating> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public VendorRating save(VendorRating rating) {
        if (rating.getId() == null) {
            rating.setId(idSequence.incrementAndGet());
        }
        store.put(rating.getId(), rating);
        return rating;
    }

    @Override
    public Optional<VendorRating> findByVendorIdAndPurchaseOrderId(Long vendorId, Long purchaseOrderId) {
        return store.values().stream()
                .filter(rating -> rating.getVendorId().equals(vendorId)
                        && rating.getPurchaseOrderId().equals(purchaseOrderId))
                .findFirst();
    }

    @Override
    public List<VendorRating> findAll() {
        return List.copyOf(store.values());
    }
}
