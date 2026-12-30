package com.procureflow.workflow.repository;

import com.procureflow.workflow.ApprovalRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ApprovalRuleJpaRepository extends JpaRepository<ApprovalRule, Long> {

    List<ApprovalRule> findAllByOrderById();
}
