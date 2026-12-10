package com.procureflow.vendor.impl;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Plain implementation holding all Vendor business rules. No Spring, no
 * OSGi - the repository is passed in through the constructor so either
 * wrapping can supply its own persistence.
 */
public class VendorServiceImpl implements VendorService {

    private final VendorRepository vendorRepository;

    public VendorServiceImpl(VendorRepository vendorRepository) {
        this.vendorRepository = vendorRepository;
    }

    @Override
    public Vendor registerVendor(VendorRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Vendor name is required");
        }
        if (request.registrationNumber() == null || request.registrationNumber().isBlank()) {
            throw new IllegalArgumentException("Vendor registration number is required");
        }

        Vendor vendor = Vendor.builder()
                .name(request.name())
                .registrationNumber(request.registrationNumber())
                .email(request.email())
                .phone(request.phone())
                .status(VendorStatus.PENDING)
                .rating(0.0)
                .ratingCount(0)
                .createdAt(LocalDateTime.now())
                .build();

        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor approveVendor(Long id) {
        Vendor vendor = findVendorById(id);
        requireStatus(vendor, VendorStatus.PENDING, "approved");
        vendor.setStatus(VendorStatus.APPROVED);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor rejectVendor(Long id, String reason) {
        Vendor vendor = findVendorById(id);
        requireStatus(vendor, VendorStatus.PENDING, "rejected");
        vendor.setStatus(VendorStatus.REJECTED);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor rateVendor(Long id, int score) {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Rating score must be between 1 and 5");
        }
        Vendor vendor = findVendorById(id);
        requireStatus(vendor, VendorStatus.APPROVED, "rated");

        double newAverage = (vendor.getRating() * vendor.getRatingCount() + score) / (vendor.getRatingCount() + 1);
        vendor.setRating(newAverage);
        vendor.setRatingCount(vendor.getRatingCount() + 1);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor suspendVendor(Long id, String reason) {
        Vendor vendor = findVendorById(id);
        requireStatus(vendor, VendorStatus.APPROVED, "suspended");
        vendor.setStatus(VendorStatus.SUSPENDED);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor reinstateVendor(Long id) {
        Vendor vendor = findVendorById(id);
        requireStatus(vendor, VendorStatus.SUSPENDED, "reinstated");
        vendor.setStatus(VendorStatus.APPROVED);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor blacklistVendor(Long id, String reason) {
        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() == VendorStatus.BLACKLISTED) {
            throw new IllegalStateException("Vendor is already blacklisted and cannot be reactivated");
        }
        vendor.setStatus(VendorStatus.BLACKLISTED);
        return vendorRepository.save(vendor);
    }

    @Override
    public Vendor getVendor(Long id) {
        return findVendorById(id);
    }

    @Override
    public List<Vendor> listVendors() {
        return vendorRepository.findAll();
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long id) {
        Vendor vendor = findVendorById(id);
        return new VendorPerformanceReport(
                vendor.getId(),
                vendor.getName(),
                vendor.getStatus(),
                vendor.getRating(),
                vendor.getRatingCount()
        );
    }

    private Vendor findVendorById(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Vendor not found: " + id));
    }

    private void requireStatus(Vendor vendor, VendorStatus required, String action) {
        if (vendor.getStatus() == VendorStatus.BLACKLISTED) {
            throw new IllegalStateException("Vendor is blacklisted and cannot be reactivated");
        }
        if (vendor.getStatus() != required) {
            throw new IllegalStateException(
                    "Vendor must be " + required + " to be " + action + ", but was " + vendor.getStatus());
        }
    }
}
