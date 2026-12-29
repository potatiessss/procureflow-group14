package com.procureflow.notification;

import java.time.LocalDateTime;

/**
 * An approval task that has waited too long, 
 * passed by Module 5 to {@link NotificationService#sendReminder}. 
 * Defined here so that Module 4 does not depend on the workflow package.
 */
public record PendingTask(
        Long approvalRequestId,
        String requestType,
        Long referenceId,
        LocalDateTime waitingSince
) {
}
