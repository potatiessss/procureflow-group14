package com.procureflow.workflow.repository;

import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.impl.ApprovalRequestRepository;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.List;
import java.util.Optional;

/** Bridges workflow-component's plain repository to Spring Data JPA. */
public class JpaApprovalRequestRepositoryAdapter implements ApprovalRequestRepository {

    private final ApprovalRequestJpaRepository jpaRepository;

    public JpaApprovalRequestRepositoryAdapter(ApprovalRequestJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public ApprovalRequest save(ApprovalRequest request) {
        try {
            return jpaRepository.save(request);
        } catch (OptimisticLockingFailureException ex) {
            throw new IllegalStateException("Approval request " + request.getId()
                    + " was just changed by someone else. Please open it again.", ex);
        }
    }

    @Override
    public Optional<ApprovalRequest> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<ApprovalRequest> findPending() {
        return jpaRepository.findByStatusOrderById(ApprovalStatus.PENDING);
    }

    @Override
    public List<ApprovalRequest> findByReference(String requestType, Long referenceId) {
        return jpaRepository.findByRequestTypeAndReferenceId(requestType, referenceId);
    }
}
