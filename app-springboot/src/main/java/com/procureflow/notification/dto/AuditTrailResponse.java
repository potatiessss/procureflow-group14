package com.procureflow.notification.dto;

import java.util.List;

// The audit trail of one request, with a short message for the user.
public record AuditTrailResponse(
        String message,
        List<AuditTrailStep> steps
) {
}
