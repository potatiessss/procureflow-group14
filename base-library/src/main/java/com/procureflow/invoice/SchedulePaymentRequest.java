package com.procureflow.invoice;

import java.time.LocalDate;

public record SchedulePaymentRequest(
        LocalDate scheduledDate,
        String paymentMethod
) {
}
