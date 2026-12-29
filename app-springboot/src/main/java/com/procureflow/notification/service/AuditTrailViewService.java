package com.procureflow.notification.service;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.dto.AuditTrailResponse;
import com.procureflow.notification.dto.AuditTrailStep;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

// Decides who may see a request's audit trail and prepares it for display.
@Service
public class AuditTrailViewService {

    private final NotificationService notificationService;

    public AuditTrailViewService(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // The action and dates are optional filters: a null value means no filter.
    public AuditTrailResponse getAuditTrail(String entityType, Long entityId, String action,
                                            LocalDate startDate, LocalDate endDate,
                                            String username, boolean canViewAnyRequest) {
        List<AuditEntry> auditTrail = notificationService.getAuditTrail(entityType, entityId);
        if (auditTrail.isEmpty()) {
            return new AuditTrailResponse("No history was found for this request", List.of());
        }
        // The first entry is the one that created the request, so its actor is the creator.
        if (!canViewAnyRequest && !auditTrail.get(0).actor().equals(username)) {
            throw new AccessDeniedException("Employees can only view requests they created");
        }

        List<AuditTrailStep> steps = toAuditTrailSteps(auditTrail).stream()
                .filter(step -> action == null || step.action().equalsIgnoreCase(action))
                .filter(step -> startDate == null || !step.timestamp().toLocalDate().isBefore(startDate))
                .filter(step -> endDate == null || !step.timestamp().toLocalDate().isAfter(endDate))
                .toList();
        return new AuditTrailResponse(steps.size() + " of " + auditTrail.size() + " steps shown", steps);
    }

    // Adds to each entry the minutes that passed since the entry before it.
    private List<AuditTrailStep> toAuditTrailSteps(List<AuditEntry> auditTrail) {
        List<AuditTrailStep> steps = new ArrayList<>();
        LocalDateTime previousTimestamp = null;
        for (AuditEntry entry : auditTrail) {
            Long minutesSincePreviousStep = previousTimestamp == null
                    ? null
                    : Duration.between(previousTimestamp, entry.timestamp()).toMinutes();
            steps.add(new AuditTrailStep(
                    entry.timestamp(), entry.action(), entry.actor(), entry.detail(), minutesSincePreviousStep));
            previousTimestamp = entry.timestamp();
        }
        return steps;
    }
}
