package com.procureflow.workflow.repository;

import com.procureflow.workflow.Delegation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DelegationJpaRepository extends JpaRepository<Delegation, Long> {

    List<Delegation> findByApprover(String approver);

    List<Delegation> findByDelegateTo(String delegateTo);
}
