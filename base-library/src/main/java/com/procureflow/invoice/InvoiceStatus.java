package com.procureflow.invoice;

/**
 * Lifecycle states for a vendor invoice in Module 3.
 */
public enum InvoiceStatus {
    CAPTURED,
    MATCHED,
    MISMATCH_FLAGGED,
    PAYMENT_SCHEDULED,
    PAID,
    REJECTED
}
