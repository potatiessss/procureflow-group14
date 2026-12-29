package com.procureflow.notification.impl;

import com.procureflow.notification.AlertRule;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

// Keeps the alert rules in memory. Used by the unit tests.
public class InMemoryAlertRuleRepository implements AlertRuleRepository {

    private final Map<Long, AlertRule> rulesById = new ConcurrentHashMap<>();
    private final AtomicLong ruleIdSequence = new AtomicLong(0);

    @Override
    public AlertRule save(AlertRule rule) {
        if (rule.getId() == null) {
            rule.setId(ruleIdSequence.incrementAndGet());
        }
        rulesById.put(rule.getId(), rule);
        return rule;
    }

    @Override
    public List<AlertRule> findByEventType(String eventType) {
        return rulesById.values().stream()
                .filter(rule -> rule.getEventType().equals(eventType))
                .sorted(Comparator.comparing(AlertRule::getId))
                .toList();
    }

    @Override
    public Optional<AlertRule> findByEventTypeAndRecipientRole(String eventType, String recipientRole) {
        return findByEventType(eventType).stream()
                .filter(rule -> rule.getRecipientRole().equals(recipientRole))
                .findFirst();
    }
}
