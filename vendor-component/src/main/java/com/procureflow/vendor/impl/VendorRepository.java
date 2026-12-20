package com.procureflow.vendor.impl;

import com.procureflow.vendor.Vendor;

import java.util.List;
import java.util.Optional;

/**
 * Plain repository contract. app-springboot backs this with Spring Data JPA
 * + PostgreSQL; app-osgi backs it with {@link InMemoryVendorRepository}.
 */
public interface VendorRepository {

    Vendor save(Vendor vendor);

    Optional<Vendor> findById(Long id);

    Optional<Vendor> findByRegistrationNumber(String registrationNumber);

    List<Vendor> findAll();
}
