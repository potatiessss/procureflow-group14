package com.procureflow.vendor.exception;

import com.procureflow.vendor.VendorStatus;

/** Thrown when an action is attempted against a vendor that is not in the required status. */
public class InvalidVendorStateException extends IllegalStateException {

    private final VendorStatus currentStatus;

    public InvalidVendorStateException(String action, VendorStatus currentStatus) {
        super("Vendor cannot be " + action + " because its current status is " + currentStatus);
        this.currentStatus = currentStatus;
    }

    public VendorStatus getCurrentStatus() {
        return currentStatus;
    }
}
