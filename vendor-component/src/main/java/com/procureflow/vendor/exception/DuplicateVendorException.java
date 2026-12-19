package com.procureflow.vendor.exception;

public class DuplicateVendorException extends IllegalStateException {

    public DuplicateVendorException(String registrationNumber) {
        super("A vendor with registration number " + registrationNumber + " already exists");
    }
}
