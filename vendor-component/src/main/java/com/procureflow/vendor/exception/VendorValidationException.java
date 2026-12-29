package com.procureflow.vendor.exception;

import java.util.List;

/** Thrown when required VendorRequest fields are blank; names every empty field at once. */
public class VendorValidationException extends IllegalArgumentException {

    private final List<String> emptyFields;

    public VendorValidationException(List<String> emptyFields) {
        super("Vendor registration is missing required fields: " + emptyFields);
        this.emptyFields = emptyFields;
    }

    public List<String> getEmptyFields() {
        return emptyFields;
    }
}
