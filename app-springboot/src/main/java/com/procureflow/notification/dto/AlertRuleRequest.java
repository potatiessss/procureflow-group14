package com.procureflow.notification.dto;

// Request body for creating or updating an alert rule. A missing active means the rule is on.
public record AlertRuleRequest(
        String eventType,
        String recipientRole,
        String messageTemplate,
        Boolean active
) {
}
