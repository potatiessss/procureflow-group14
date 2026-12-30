package com.procureflow.workflow.repository;

import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.impl.ApprovalRuleRepository;

import java.util.List;
import java.util.Optional;

/** Bridges workflow-component's plain repository to Spring Data JPA. */
public class JpaApprovalRuleRepositoryAdapter implements ApprovalRuleRepository {

    private final ApprovalRuleJpaRepository jpaRepository;

    public JpaApprovalRuleRepositoryAdapter(ApprovalRuleJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public ApprovalRule save(ApprovalRule rule) {
        return jpaRepository.save(rule);
    }

    @Override
    public Optional<ApprovalRule> findById(Long id) {
        return jpaRepository.findById(id);
    }

    @Override
    public List<ApprovalRule> findAll() {
        return jpaRepository.findAllByOrderById();
    }
}
