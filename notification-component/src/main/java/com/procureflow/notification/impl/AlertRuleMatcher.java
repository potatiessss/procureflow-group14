package com.procureflow.notification.impl;

import com.procureflow.notification.AlertRule;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

// Match Alert Rules: decides which roles receive an event and with what text.
class AlertRuleMatcher {

    private static final Logger log = Logger.getLogger(AlertRuleMatcher.class.getName());
    private static final String MESSAGE_PLACEHOLDER = "{message}";

    private final AlertRuleRepository alertRuleRepository;

    AlertRuleMatcher(AlertRuleRepository alertRuleRepository) {
        this.alertRuleRepository = alertRuleRepository;
    }

    /**
     * Returns the alert text for each role that should be told. 
     * The module's own role is included unless an INACTIVE rule switches this event off for it.
     */
    Map<String, String> matchAlertRules(String eventType, String moduleRole, String moduleMessage) {
        List<AlertRule> matchingRules = alertRuleRepository.findByEventType(eventType);

        Map<String, String> messageByRole = new LinkedHashMap<>();
        messageByRole.put(moduleRole, moduleMessage);

        for (AlertRule rule : matchingRules) {
            if (rule.isActive()) {
                messageByRole.put(rule.getRecipientRole(),
                        rule.getMessageTemplate().replace(MESSAGE_PLACEHOLDER, moduleMessage));
            } else {
                messageByRole.remove(rule.getRecipientRole());
                log.info("Alert " + eventType + " skipped for " + rule.getRecipientRole() + ": rule is INACTIVE");
            }
        }
        return messageByRole;
    }

    // Creates the rule, or updates it if this event type and role already have one.
    void saveAlertRule(String eventType, String recipientRole, String messageTemplate, boolean active) {
        NotificationValidator.requireEventType(eventType);
        NotificationValidator.requireRecipientRole(recipientRole);
        NotificationValidator.requireText(messageTemplate, "Message template");

        AlertRule rule = alertRuleRepository.findByEventTypeAndRecipientRole(eventType, recipientRole)
                .orElseGet(() -> AlertRule.builder()
                        .eventType(eventType)
                        .recipientRole(recipientRole)
                        .build());
        rule.setMessageTemplate(messageTemplate);
        rule.setActive(active);
        alertRuleRepository.save(rule);
    }
}
