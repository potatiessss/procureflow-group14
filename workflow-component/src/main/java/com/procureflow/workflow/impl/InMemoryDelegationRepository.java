package com.procureflow.workflow.impl;

import com.procureflow.workflow.Delegation;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;

/** Used by the OSGi version and the unit tests. */
public class InMemoryDelegationRepository implements DelegationRepository {

    private final List<Delegation> delegations = new CopyOnWriteArrayList<>();
    private final AtomicLong idSequence = new AtomicLong();

    @Override
    public Delegation save(Delegation delegation) {
        delegation.setId(idSequence.incrementAndGet());
        delegations.add(delegation);
        return delegation;
    }

    @Override
    public List<Delegation> findByApprover(String approver) {
        return delegations.stream().filter(delegation -> delegation.getApprover().equals(approver)).toList();
    }

    @Override
    public List<Delegation> findByDelegateTo(String delegateTo) {
        return delegations.stream().filter(delegation -> delegation.getDelegateTo().equals(delegateTo)).toList();
    }
}
