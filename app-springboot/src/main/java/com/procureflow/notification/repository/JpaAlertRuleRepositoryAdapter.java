package com.procureflow.notification.repository;

import com.procureflow.notification.AlertRule;
import com.procureflow.notification.impl.AlertRuleRepository;

import java.util.List;
import java.util.Optional;

// Bridges notification-component's plain AlertRuleRepository to Spring Data JPA.
public class JpaAlertRuleRepositoryAdapter implements AlertRuleRepository {

    private final AlertRuleJpaRepository alertRuleJpaRepository;

    public JpaAlertRuleRepositoryAdapter(AlertRuleJpaRepository alertRuleJpaRepository) {
        this.alertRuleJpaRepository = alertRuleJpaRepository;
    }

    @Override
    public AlertRule save(AlertRule rule) {
        return alertRuleJpaRepository.save(rule);
    }

    @Override
    public List<AlertRule> findByEventType(String eventType) {
        return alertRuleJpaRepository.findByEventTypeOrderById(eventType);
    }

    @Override
    public Optional<AlertRule> findByEventTypeAndRecipientRole(String eventType, String recipientRole) {
        return alertRuleJpaRepository.findByEventTypeAndRecipientRole(eventType, recipientRole);
    }
}
