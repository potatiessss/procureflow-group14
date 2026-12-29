package com.procureflow.vendor.repository;

import com.procureflow.vendor.VendorInvoiceMismatch;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendorMismatchJpaRepository extends JpaRepository<VendorInvoiceMismatch, Long> {
}
