package com.procureflow.workflow.repository;

import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.impl.DelegationRepository;

import java.util.List;

/** Bridges workflow-component's plain repository to Spring Data JPA. */
public class JpaDelegationRepositoryAdapter implements DelegationRepository {

    private final DelegationJpaRepository jpaRepository;

    public JpaDelegationRepositoryAdapter(DelegationJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Delegation save(Delegation delegation) {
        return jpaRepository.save(delegation);
    }

    @Override
    public List<Delegation> findByApprover(String approver) {
        return jpaRepository.findByApprover(approver);
    }

    @Override
    public List<Delegation> findByDelegateTo(String delegateTo) {
        return jpaRepository.findByDelegateTo(delegateTo);
    }
}
