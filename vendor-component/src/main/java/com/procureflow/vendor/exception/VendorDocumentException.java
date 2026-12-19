package com.procureflow.vendor.exception;

import java.util.List;

/** Thrown by VendorDocumentVerifier; lists every problem found, not just the first. */
public class VendorDocumentException extends IllegalArgumentException {

    private final List<String> problems;

    public VendorDocumentException(List<String> problems) {
        super("Vendor documents failed verification: " + problems);
        this.problems = problems;
    }

    public List<String> getProblems() {
        return problems;
    }
}
