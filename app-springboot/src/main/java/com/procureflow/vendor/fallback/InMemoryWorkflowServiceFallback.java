package com.procureflow.vendor.fallback;

import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

/**
 * Stands in for Module 5 until the real WorkflowService bean exists. Plain
 * Java on purpose, even though it only ever runs inside app-springboot -
 * it is wired in as a bean, not written as one.
 */
public class InMemoryWorkflowServiceFallback implements WorkflowService {

    private static final Logger log = Logger.getLogger(InMemoryWorkflowServiceFallback.class.getName());

    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy) {
        long id = idSequence.incrementAndGet();
        log.info("[fallback] startApproval " + requestType + " #" + referenceId + " -> approval id " + id);
        return id;
    }

    @Override
    public ApprovalStatus getStatus(Long approvalRequestId) {
        return ApprovalStatus.PENDING;
    }

    @Override
    public void approve(Long approvalRequestId, String approver, String comment) {
        log.info("[fallback] approve " + approvalRequestId + " by " + approver);
    }

    @Override
    public void reject(Long approvalRequestId, String approver, String comment) {
        log.info("[fallback] reject " + approvalRequestId + " by " + approver);
    }
}
