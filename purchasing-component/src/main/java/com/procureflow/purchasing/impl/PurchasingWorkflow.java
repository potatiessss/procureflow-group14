package com.procureflow.purchasing.impl;

import com.procureflow.notification.NotificationService;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.util.Objects;

public class PurchasingWorkflow {

    private final WorkflowService workflow;
    private final NotificationService notifications;

    public PurchasingWorkflow(WorkflowService workflow,
                              NotificationService notifications) {

        this.workflow = Objects.requireNonNull(workflow);
        this.notifications = Objects.requireNonNull(notifications);
    }

    // UC2.1 - Submit for Approval (Module 5)
    public Long startApproval(Long requisitionId, BigDecimal amount,
                              String department, String requestedBy) {

        if (requisitionId == null || requestedBy == null || requestedBy.isBlank()) {
            throw new IllegalArgumentException("Requisition ID and requester are required");
        }

        Long approvalId = workflow.startApproval(
                "PURCHASE_REQUISITION", requisitionId, amount, department, requestedBy);

        if (approvalId == null) {
            throw new IllegalStateException("Workflow returned no approval ID");
        }

        return approvalId;
    }

    public void requisitionSubmitted(Long requisitionId) {
        notifications.sendAlert("REQUISITION_SUBMITTED", "MANAGER",
                "Purchase requisition #" + requisitionId + " submitted for approval");
    }

    public void orderCancelled(Long orderId, String actor) {
        notifications.recordAudit("PURCHASE_ORDER", orderId, "CANCELLED", actor,
                "Purchase order #" + orderId + " cancelled");
    }

    // UC2.3 - Verify workflow approval
    public void requireApproval(Long approvalId) {

        if (approvalId == null) {
            throw new IllegalArgumentException("No approval request is linked");
        }

        ApprovalStatus status = workflow.getStatus(approvalId);

        if (status != ApprovalStatus.APPROVED) {
            throw new IllegalArgumentException("Approval required. Current status: " + status);
        }
    }

    // UC2.3 - Send notification and record audit trail (Module 4)
    public void orderCreated(Long orderId, Long requisitionId, String actor) {

        if (orderId == null || requisitionId == null || actor == null || actor.isBlank()) {
            throw new IllegalArgumentException("Order ID, requisition ID and actor are required");
        }

        String message = "Purchase order #" + orderId
                + " created for requisition #" + requisitionId;

        notifications.recordAudit("PURCHASE_ORDER", orderId,
                "PURCHASE_ORDER_CREATED", actor, message);

        notifications.sendAlert("PURCHASE_ORDER_CREATED", "EMPLOYEE", message);
    }
}