package com.procureflow.notification.dto;

import java.time.LocalDateTime;

// One audit entry and how long it came after the entry before it.
public record AuditTrailStep(
        LocalDateTime timestamp,
        String action,
        String actor,
        String detail,
        Long minutesSincePreviousStep
) {
}
