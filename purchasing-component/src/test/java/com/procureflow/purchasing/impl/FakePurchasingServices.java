package com.procureflow.purchasing.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class FakePurchasingServices
        implements WorkflowService, NotificationService {

    private long nextId = 1000;

    private final Map<Long, ApprovalStatus> statuses =
            new HashMap<>();

    final List<String> alerts = new ArrayList<>();

    private final List<AuditEntry> audits =
            new ArrayList<>();

    PurchasingWorkflow workflow() {
        return new PurchasingWorkflow(this, this);
    }

    // Module 5 - Start approval request
    @Override
    public Long startApproval(
            String requestType,
            Long referenceId,
            BigDecimal amount,
            String department,
            String requestedBy) {

        Long id = ++nextId;

        statuses.put(id, ApprovalStatus.PENDING);

        return id;
    }

    // Module 5 - Retrieve approval status
    @Override
    public ApprovalStatus getStatus(Long id) {

        if (!statuses.containsKey(id)) {
            throw new IllegalArgumentException(
                    "Unknown approval ID");
        }

        return statuses.get(id);
    }

    // Module 5 - Approve request
    @Override
    public void approve(
            Long id,
            String approver,
            String comment) {

        decide(id, ApprovalStatus.APPROVED);
    }

    // Module 5 - Reject request
    @Override
    public void reject(
            Long id,
            String approver,
            String comment) {

        decide(id, ApprovalStatus.REJECTED);
    }

    private void decide(
            Long id,
            ApprovalStatus decision) {

        if (getStatus(id) != ApprovalStatus.PENDING) {
            throw new IllegalStateException(
                    "Approval already decided");
        }

        statuses.put(id, decision);
    }

    // Module 4 - Capture notification
    @Override
    public void sendAlert(
            String eventType,
            String role,
            String message) {

        alerts.add(eventType + "|" + role + "|" + message);
    }

    // Module 4 - Record audit trail
    @Override
    public void recordAudit(
            String entityType,
            Long entityId,
            String action,
            String actor,
            String detail) {

        audits.add(new AuditEntry(
                entityType,
                entityId,
                action,
                actor,
                detail,
                LocalDateTime.now()));
    }

    // Module 4 - Retrieve audit trail
    @Override
    public List<AuditEntry> getAuditTrail(
            String entityType,
            Long entityId) {

        return audits.stream()
                .filter(entry ->
                        entry.entityType().equals(entityType))
                .filter(entry ->
                        entry.entityId().equals(entityId))
                .toList();
    }
}