package com.procureflow.vendor.exception;

import com.procureflow.vendor.VendorRating;

/** Thrown when a purchase order has already been rated; carries the existing rating. */
public class AlreadyRatedException extends IllegalStateException {

    private final VendorRating existingRating;

    public AlreadyRatedException(VendorRating existingRating) {
        super("Purchase order " + existingRating.getPurchaseOrderId() + " has already been rated");
        this.existingRating = existingRating;
    }

    public VendorRating getExistingRating() {
        return existingRating;
    }
}
