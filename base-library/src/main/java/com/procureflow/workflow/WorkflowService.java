package com.procureflow.workflow;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Module 5 (Workflow & Approval Engine) business contract.
 */
public interface WorkflowService {

    // Finds the matching rule, starts level 1 and returns the approval request id (UC5.2).
    Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy);

    ApprovalStatus getStatus(Long approvalRequestId);

    // Approves the current level. The request is APPROVED once its last level is approved (UC5.3).
    void approve(Long approvalRequestId, String approver, String comment);

    void reject(Long approvalRequestId, String approver, String comment);

    // Sends the request back to the requester, who can submit it again with startApproval (UC5.3).
    default void requestChanges(Long approvalRequestId, String approver, String comment) {
        throw notAvailable();
    }

    // The requests this user can decide now, including those of approvers who delegated to them (UC5.3).
    default List<ApprovalRequest> getPendingTasks(String approver) {
        throw notAvailable();
    }

    default ApprovalRequest getApprovalRequest(Long approvalRequestId) {
        throw notAvailable();
    }

    // Lets another manager or administrator decide this approver's tasks for a period (UC5.4).
    default Delegation delegate(String approver, String delegateTo, LocalDate startDate, LocalDate endDate, String reason) {
        throw notAvailable();
    }

    // Reminds approvers after 24 hours and passes overdue levels to their escalation contact (UC5.5).
    default EscalationSummary escalateOverdue(LocalDateTime asOf) {
        throw notAvailable();
    }

    // Creates the rule, or updates it when it has an id. An inactive rule is ignored (UC5.1).
    default ApprovalRule saveApprovalRule(ApprovalRule rule, String admin) {
        throw notAvailable();
    }

    default List<ApprovalRule> getApprovalRules() {
        throw notAvailable();
    }

    private static UnsupportedOperationException notAvailable() {
        return new UnsupportedOperationException("Module 5 (WorkflowService) is not available");
    }
}
