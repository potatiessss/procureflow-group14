package com.procureflow.vendor.exception;

/** Thrown when rateVendor is called before recordDelivery for the same vendor/purchase order. */
public class DeliveryNotRecordedException extends IllegalStateException {

    public DeliveryNotRecordedException(Long vendorId, Long purchaseOrderId) {
        super("No delivery recorded for vendor " + vendorId + " and purchase order " + purchaseOrderId);
    }
}
