package com.procureflow.workflow.repository;

import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRequestJpaRepository extends JpaRepository<ApprovalRequest, Long> {

    List<ApprovalRequest> findByStatusOrderById(ApprovalStatus status);

    List<ApprovalRequest> findByRequestTypeAndReferenceId(String requestType, Long referenceId);
}
