package com.procureflow.vendor.impl;

import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** In-memory fake standing in for Module 5 until the real WorkflowService exists. */
public class FakeWorkflowService implements WorkflowService {

    private final Map<Long, ApprovalStatus> statuses = new HashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    @Override
    public Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy) {
        long id = idSequence.incrementAndGet();
        statuses.put(id, ApprovalStatus.PENDING);
        return id;
    }

    @Override
    public ApprovalStatus getStatus(Long approvalRequestId) {
        return statuses.getOrDefault(approvalRequestId, ApprovalStatus.PENDING);
    }

    @Override
    public void approve(Long approvalRequestId, String approver, String comment) {
        statuses.put(approvalRequestId, ApprovalStatus.APPROVED);
    }

    @Override
    public void reject(Long approvalRequestId, String approver, String comment) {
        statuses.put(approvalRequestId, ApprovalStatus.REJECTED);
    }
}
