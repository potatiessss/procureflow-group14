package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRule;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Checks an approval rule before it is saved (UC5.1). */
public class ApprovalRuleValidator {

    public static final String VENDOR_ONBOARDING = "VENDOR_ONBOARDING";
    public static final String PURCHASE_REQUISITION = "PURCHASE_REQUISITION";

    // A time limit must be longer than this, so an approver is always reminded before the level is escalated.
    static final int REMINDER_AFTER_HOURS = 24;

    private static final Set<String> REQUEST_TYPES = Set.of(VENDOR_ONBOARDING, PURCHASE_REQUISITION);

    private final ApproverResolver approverResolver;

    ApprovalRuleValidator(ApproverResolver approverResolver) {
        this.approverResolver = approverResolver;
    }

    static void requireRequestType(String requestType) {
        if (requestType == null || !REQUEST_TYPES.contains(requestType)) {
            throw new IllegalArgumentException("Request type must be VENDOR_ONBOARDING or PURCHASE_REQUISITION: " + requestType);
        }
    }

    void validate(ApprovalRule rule, List<ApprovalRule> existingRules) {
        requireRequestType(rule.getRequestType());
        if (rule.getMinAmount() == null || rule.getMinAmount().signum() < 0) {
            throw new IllegalArgumentException("The minimum amount must be 0 or more");
        }
        if (rule.getMaxAmount() != null && rule.getMaxAmount().compareTo(rule.getMinAmount()) <= 0) {
            throw new IllegalArgumentException("The maximum amount must be greater than the minimum amount");
        }
        if (rule.getLevels() == null || rule.getLevels().isEmpty()) {
            throw new IllegalArgumentException("A rule needs at least one approval level");
        }
        for (int i = 0; i < rule.getLevels().size(); i++) {
            validateLevel(rule.getLevels().get(i), i + 1);
        }
        if (rule.isActive()) {
            existingRules.stream()
                    .filter(existing -> existing.isActive() && !existing.getId().equals(rule.getId()))
                    .filter(existing -> overlaps(existing, rule))
                    .findFirst()
                    .ifPresent(existing -> {
                        throw new IllegalStateException("The amount range overlaps active rule " + existing.getId());
                    });
        }
    }

    private void validateLevel(ApprovalLevel level, int levelNumber) {
        if (!approverResolver.canApprove(level.getApprover())) {
            throw new IllegalArgumentException("Level " + levelNumber
                    + ": the approver must be MANAGER, ADMIN or an active manager or administrator");
        }
        if (!approverResolver.canApprove(level.getEscalationContact())) {
            throw new IllegalArgumentException("Level " + levelNumber
                    + ": the escalation contact must be MANAGER, ADMIN or an active manager or administrator");
        }
        if (level.getTimeLimitHours() <= REMINDER_AFTER_HOURS) {
            throw new IllegalArgumentException("Level " + levelNumber
                    + ": the time limit must be longer than " + REMINDER_AFTER_HOURS + " hours");
        }
    }

    private boolean overlaps(ApprovalRule first, ApprovalRule second) {
        return first.getRequestType().equals(second.getRequestType())
                && sameDepartment(first.getDepartment(), second.getDepartment())
                && startsBeforeEnd(first.getMinAmount(), second.getMaxAmount())
                && startsBeforeEnd(second.getMinAmount(), first.getMaxAmount());
    }

    private boolean sameDepartment(String first, String second) {
        return first == null ? second == null : first.equalsIgnoreCase(second);
    }

    private boolean startsBeforeEnd(BigDecimal minAmount, BigDecimal maxAmount) {
        return maxAmount == null || minAmount.compareTo(maxAmount) < 0;
    }
}
