package com.procureflow.notification.impl;

import java.util.Set;
import java.util.regex.Pattern;

// Input checks shared by the classes in this module.
final class NotificationValidator {

    private static final Set<String> VALID_RECIPIENT_ROLES = Set.of("ADMIN", "MANAGER", "EMPLOYEE");
    private static final Pattern EVENT_TYPE_FORMAT = Pattern.compile("[A-Z][A-Z0-9_]*");

    private NotificationValidator() {
    }

    // Refuses a value that is null or blank.
    static void requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
    }

    // Refuses an event type that is not written like VENDOR_APPROVED.
    static void requireEventType(String eventType) {
        if (eventType == null || !EVENT_TYPE_FORMAT.matcher(eventType).matches()) {
            throw new IllegalArgumentException(
                    "Event type must be in capital letters, for example VENDOR_APPROVED: " + eventType);
        }
    }

    // Refuses a role other than ADMIN, MANAGER or EMPLOYEE.
    static void requireRecipientRole(String recipientRole) {
        if (recipientRole == null || !VALID_RECIPIENT_ROLES.contains(recipientRole)) {
            throw new IllegalArgumentException("Recipient role must be ADMIN, MANAGER or EMPLOYEE: " + recipientRole);
        }
    }
}
