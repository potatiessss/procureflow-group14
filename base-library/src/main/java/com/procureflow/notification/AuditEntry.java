package com.procureflow.notification;

import java.time.LocalDateTime;

public record AuditEntry(
        String entityType,
        Long entityId,
        String action,
        String actor,
        String detail,
        LocalDateTime timestamp
) {
}
