package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRule;

import java.math.BigDecimal;
import java.util.List;

/**
 * The rules a new installation starts with, so vendors and requisitions can be submitted straight away:
 * a manager approves small amounts, and from RM 5,000 an administrator approves as well.
 */
public final class DefaultApprovalRules {

    public static final BigDecimal ADMIN_THRESHOLD = new BigDecimal("5000");

    private static final int TIME_LIMIT_HOURS = 48;

    private DefaultApprovalRules() {
    }

    // Does nothing once any rule exists, so an administrator's changes are kept after a restart.
    public static void addIfEmpty(ApprovalRuleRepository repository) {
        if (!repository.findAll().isEmpty()) {
            return;
        }
        // Module 1's approve and reject endpoints are for managers only, so an overdue vendor stays
        // with the managers and the administrators are alerted instead.
        repository.save(rule(ApprovalRuleValidator.VENDOR_ONBOARDING, BigDecimal.ZERO, null,
                List.of(new ApprovalLevel("MANAGER", TIME_LIMIT_HOURS, "MANAGER"))));

        ApprovalLevel manager = new ApprovalLevel("MANAGER", TIME_LIMIT_HOURS, "ADMIN");
        ApprovalLevel admin = new ApprovalLevel("ADMIN", TIME_LIMIT_HOURS, "ADMIN");
        repository.save(rule(ApprovalRuleValidator.PURCHASE_REQUISITION, BigDecimal.ZERO, ADMIN_THRESHOLD, List.of(manager)));
        repository.save(rule(ApprovalRuleValidator.PURCHASE_REQUISITION, ADMIN_THRESHOLD, null, List.of(manager, admin)));
    }

    private static ApprovalRule rule(String requestType, BigDecimal minAmount, BigDecimal maxAmount, List<ApprovalLevel> levels) {
        return ApprovalRule.builder()
                .requestType(requestType)
                .minAmount(minAmount)
                .maxAmount(maxAmount)
                .active(true)
                .levels(levels)
                .build();
    }
}
