package com.procureflow.invoice;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceCaptureRequest(
        String invoiceNumber,
        Long vendorId,
        Long purchaseOrderId,
        int invoicedQuantity,
        BigDecimal invoicedUnitPrice,
        LocalDate invoiceDate,
        LocalDate dueDate
) {
}
