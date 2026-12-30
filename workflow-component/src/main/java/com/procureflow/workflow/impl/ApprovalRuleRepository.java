package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalRule;

import java.util.List;
import java.util.Optional;

public interface ApprovalRuleRepository {

    ApprovalRule save(ApprovalRule rule);

    Optional<ApprovalRule> findById(Long id);

    List<ApprovalRule> findAll();
}
