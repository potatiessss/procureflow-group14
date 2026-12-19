package com.procureflow.workflow;

import java.math.BigDecimal;

/**
 * Module 5 (Workflow & Approval Engine) business contract.
 */
public interface WorkflowService {

    Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy);

    ApprovalStatus getStatus(Long approvalRequestId);

    void approve(Long approvalRequestId, String approver, String comment);

    void reject(Long approvalRequestId, String approver, String comment);

    // Other methods to be added by the module owner.
}
