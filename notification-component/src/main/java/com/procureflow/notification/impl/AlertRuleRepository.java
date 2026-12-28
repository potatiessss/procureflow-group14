package com.procureflow.notification.impl;

import com.procureflow.notification.AlertRule;

import java.util.List;
import java.util.Optional;

// Stores the alert rules set by the administrator.
public interface AlertRuleRepository {

    // Creates the rule, or updates it if it already has an ID.
    AlertRule save(AlertRule rule);

    // All rules for one event type, active and inactive.
    List<AlertRule> findByEventType(String eventType);

    // The rule for one event type and role, or empty if there is none.
    Optional<AlertRule> findByEventTypeAndRecipientRole(String eventType, String recipientRole);
}
