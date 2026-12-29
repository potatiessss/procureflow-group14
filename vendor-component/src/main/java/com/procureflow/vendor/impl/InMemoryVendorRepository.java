package com.procureflow.vendor.impl;

import com.procureflow.vendor.Vendor;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * No framework, no database - used by the OSGi wrapper (where JPA would add
 * a lot of complexity for little benefit, see root README) and reused as the
 * fake repository in unit tests.
 */
public class InMemoryVendorRepository implements VendorRepository {

    private final Map<Long, Vendor> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public Vendor save(Vendor vendor) {
        if (vendor.getId() == null) {
            vendor.setId(idSequence.incrementAndGet());
        }
        store.put(vendor.getId(), vendor);
        return vendor;
    }

    @Override
    public Optional<Vendor> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public Optional<Vendor> findByRegistrationNumber(String registrationNumber) {
        return store.values().stream()
                .filter(vendor -> vendor.getRegistrationNumber().equals(registrationNumber))
                .findFirst();
    }

    @Override
    public List<Vendor> findAll() {
        return List.copyOf(store.values());
    }
}
