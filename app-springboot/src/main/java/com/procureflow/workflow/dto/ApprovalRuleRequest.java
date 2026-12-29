package com.procureflow.workflow.dto;

import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** No department means any department, and no maxAmount means no upper limit. */
public record ApprovalRuleRequest(
        String requestType,
        String department,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        Boolean active,
        List<ApprovalLevel> levels
) {

    public ApprovalRule toRule(Long id) {
        return ApprovalRule.builder()
                .id(id)
                .requestType(requestType)
                .department(department)
                .minAmount(minAmount)
                .maxAmount(maxAmount)
                .active(active == null || active)
                .levels(levels == null ? null : new ArrayList<>(levels))
                .build();
    }
}
