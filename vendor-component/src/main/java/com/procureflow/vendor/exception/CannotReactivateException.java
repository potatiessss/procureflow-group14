package com.procureflow.vendor.exception;

/** Thrown when reactivateVendor is called on a vendor that is blacklisted (permanent, no way back). */
public class CannotReactivateException extends IllegalStateException {

    public CannotReactivateException(Long vendorId) {
        super("Vendor " + vendorId + " is blacklisted and cannot be reactivated");
    }
}
