package com.procureflow.vendor.repository;

import com.procureflow.vendor.Vendor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/** Spring Data JPA does the real persistence work; the adapter below exposes it as a plain VendorRepository. */
public interface VendorJpaRepository extends JpaRepository<Vendor, Long> {

    Optional<Vendor> findByRegistrationNumber(String registrationNumber);
}
