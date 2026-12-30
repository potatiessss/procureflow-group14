package com.procureflow.workflow.impl;

import com.procureflow.workflow.Delegation;

import java.util.List;

public interface DelegationRepository {

    Delegation save(Delegation delegation);

    List<Delegation> findByApprover(String approver);

    List<Delegation> findByDelegateTo(String delegateTo);
}
