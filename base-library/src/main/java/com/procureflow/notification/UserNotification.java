package com.procureflow.notification;

import java.time.LocalDateTime;

// One alert as seen by one user, with that user's own read status.
public record UserNotification(
        Long alertId,
        AlertType alertType,
        String eventType,
        String message,
        LocalDateTime sentAt,
        AlertStatus status,
        LocalDateTime readAt
) {
}
