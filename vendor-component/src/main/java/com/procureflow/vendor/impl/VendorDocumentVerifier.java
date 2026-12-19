package com.procureflow.vendor.impl;

import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.exception.VendorDocumentException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The «include» Verify Vendor Documents use case (UC1.1). Plain Java, no
 * state - called by VendorServiceImpl before a vendor is saved.
 */
public class VendorDocumentVerifier {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf", "image/jpeg", "image/png");

    private static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    public void verify(List<VendorDocument> documents) {
        List<String> problems = new ArrayList<>();

        if (documents == null) {
            documents = List.of();
        }

        for (DocumentType required : DocumentType.values()) {
            boolean present = documents.stream().anyMatch(doc -> doc.getType() == required);
            if (!present) {
                problems.add("Missing required document: " + required);
            }
        }

        for (VendorDocument document : documents) {
            String label = document.getType() + " (" + document.getFileName() + ")";

            if (document.getContentType() == null || !ALLOWED_CONTENT_TYPES.contains(document.getContentType())) {
                problems.add(label + " has an unsupported content type: " + document.getContentType());
            }

            if (document.getSizeBytes() > MAX_SIZE_BYTES) {
                problems.add(label + " exceeds the 5 MB size limit");
            }

            if (document.getExpiryDate() != null && !document.getExpiryDate().isAfter(LocalDate.now())) {
                problems.add(label + " has already expired or expires today: " + document.getExpiryDate());
            }
        }

        if (!problems.isEmpty()) {
            throw new VendorDocumentException(problems);
        }
    }
}
