package com.procureflow.workflow.dto;

import com.procureflow.notification.AuditEntry;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** An approval request with its earlier decisions, which are read from Module 4's audit trail. */
public record ApprovalResponse(
        Long approvalRequestId,
        String requestType,
        Long referenceId,
        BigDecimal amount,
        String department,
        String requestedBy,
        ApprovalStatus status,
        int currentLevel,
        int totalLevels,
        String assignedTo,
        LocalDateTime dueAt,
        boolean escalated,
        List<HistoryEntry> history
) {

    public record HistoryEntry(String action, String actor, String detail, LocalDateTime time) {
    }

    public static ApprovalResponse from(ApprovalRequest request, List<AuditEntry> auditTrail) {
        return new ApprovalResponse(
                request.getId(),
                request.getRequestType(),
                request.getReferenceId(),
                request.getAmount(),
                request.getDepartment(),
                request.getRequestedBy(),
                request.getStatus(),
                request.getCurrentLevel(),
                request.getLevels().size(),
                request.getAssignedTo(),
                request.getDueAt(),
                request.isEscalated(),
                auditTrail.stream()
                        .map(entry -> new HistoryEntry(entry.action(), entry.actor(), entry.detail(), entry.timestamp()))
                        .toList());
    }
}
