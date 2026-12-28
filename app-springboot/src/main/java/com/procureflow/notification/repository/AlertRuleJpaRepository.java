package com.procureflow.notification.repository;

import com.procureflow.notification.AlertRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Reads and saves rows of the alert_rules table.
@Repository
public interface AlertRuleJpaRepository extends JpaRepository<AlertRule, Long> {

    // All rules for one event type, in the order they were created.
    List<AlertRule> findByEventTypeOrderById(String eventType);

    // The rule for one event type and role, if there is one.
    Optional<AlertRule> findByEventTypeAndRecipientRole(String eventType, String recipientRole);
}
