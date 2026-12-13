package com.procureflow.purchasing.impl;

import com.procureflow.vendor.*;
import java.util.List;

public class FakeVendorService implements VendorService {

    @Override
    public Vendor getVendor(Long id) {

        Vendor vendor = new Vendor();
        vendor.setId(id);

        if (id >= 1 && id <= 3) {
            vendor.setStatus(VendorStatus.APPROVED);
        } else {
            vendor.setStatus(VendorStatus.SUSPENDED);
        }

        return vendor;
    }

    @Override
    public Vendor registerVendor(VendorRequest request) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor approveVendor(Long id) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor rejectVendor(Long id, String reason) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor rateVendor(Long id, int score) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor suspendVendor(Long id, String reason) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor reinstateVendor(Long id) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Vendor blacklistVendor(Long id, String reason) {
        throw new UnsupportedOperationException();
    }

    @Override
    public List<Vendor> listVendors() {
        throw new UnsupportedOperationException();
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long id) {
        throw new UnsupportedOperationException();
    }
}