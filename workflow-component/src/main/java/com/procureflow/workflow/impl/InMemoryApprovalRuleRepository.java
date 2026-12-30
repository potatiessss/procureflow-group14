package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalRule;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/** Used by the OSGi version and the unit tests. */
public class InMemoryApprovalRuleRepository implements ApprovalRuleRepository {

    private final Map<Long, ApprovalRule> rules = new ConcurrentSkipListMap<>();
    private final AtomicLong idSequence = new AtomicLong();

    @Override
    public ApprovalRule save(ApprovalRule rule) {
        if (rule.getId() == null) {
            rule.setId(idSequence.incrementAndGet());
        }
        rules.put(rule.getId(), rule);
        return rule;
    }

    @Override
    public Optional<ApprovalRule> findById(Long id) {
        return Optional.ofNullable(rules.get(id));
    }

    @Override
    public List<ApprovalRule> findAll() {
        return List.copyOf(rules.values());
    }
}
