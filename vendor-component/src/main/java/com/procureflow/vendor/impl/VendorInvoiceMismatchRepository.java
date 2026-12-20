package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorInvoiceMismatch;

import java.util.List;

public interface VendorInvoiceMismatchRepository {

    VendorInvoiceMismatch save(VendorInvoiceMismatch mismatch);

    List<VendorInvoiceMismatch> findAll();
}
