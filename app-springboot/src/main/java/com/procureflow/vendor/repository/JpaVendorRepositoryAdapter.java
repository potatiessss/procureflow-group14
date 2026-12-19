package com.procureflow.vendor.repository;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.impl.VendorRepository;

import java.util.List;
import java.util.Optional;

/** Bridges vendor-component's plain VendorRepository interface to Spring Data JPA + PostgreSQL. */
public class JpaVendorRepositoryAdapter implements VendorRepository {

    private final VendorJpaRepository jpaRepository;

    public JpaVendorRepositoryAdapter(VendorJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Vendor save(Vendor vendor) {
        return jpaRepository.save(vendor);
    }

    @Override
    public Optional<Vendor> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public Optional<Vendor> findByRegistrationNumber(String registrationNumber) {
        return jpaRepository.findByRegistrationNumber(registrationNumber);
    }

    @Override
    public List<Vendor> findAll() {
        return jpaRepository.findAll();
    }
}
