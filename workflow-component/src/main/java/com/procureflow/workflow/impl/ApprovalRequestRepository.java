package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalRequest;

import java.util.List;
import java.util.Optional;

public interface ApprovalRequestRepository {

    ApprovalRequest save(ApprovalRequest request);

    Optional<ApprovalRequest> findById(Long id);

    // Oldest first.
    List<ApprovalRequest> findPending();

    List<ApprovalRequest> findByReference(String requestType, Long referenceId);
}
