package com.procureflow.invoice;

/**
 * Outcome of 3-way matching (Purchase Order, Goods Receipt, and Invoice).
 */
public enum MatchStatus {
    PENDING,
    MATCHED,
    MISMATCH_QUANTITY,
    MISMATCH_PRICE,
    MISMATCH_BOTH,
    RESOLVED
}
