package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorInvoiceMismatch;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryVendorInvoiceMismatchRepository implements VendorInvoiceMismatchRepository {

    private final Map<Long, VendorInvoiceMismatch> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public VendorInvoiceMismatch save(VendorInvoiceMismatch mismatch) {
        if (mismatch.getId() == null) {
            mismatch.setId(idSequence.incrementAndGet());
        }
        store.put(mismatch.getId(), mismatch);
        return mismatch;
    }

    @Override
    public List<VendorInvoiceMismatch> findAll() {
        return List.copyOf(store.values());
    }
}
