package com.procureflow.vendor.impl;

import com.procureflow.vendor.VendorDocument;

import java.util.List;

public interface VendorDocumentRepository {

    VendorDocument save(VendorDocument document);

    List<VendorDocument> findByVendorId(Long vendorId);
}
