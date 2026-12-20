package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorDocument;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class InMemoryVendorDocumentRepository implements VendorDocumentRepository {

    private final Map<Long, VendorDocument> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public VendorDocument save(VendorDocument document) {
        if (document.getId() == null) {
            document.setId(idSequence.incrementAndGet());
        }
        store.put(document.getId(), document);
        return document;
    }

    @Override
    public List<VendorDocument> findByVendorId(Long vendorId) {
        return store.values().stream()
                .filter(document -> document.getVendorId().equals(vendorId))
                .collect(Collectors.toList());
    }
}
