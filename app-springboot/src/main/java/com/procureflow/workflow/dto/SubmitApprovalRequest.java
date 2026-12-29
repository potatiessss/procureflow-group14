package com.procureflow.workflow.dto;

import java.math.BigDecimal;

public record SubmitApprovalRequest(Long requisitionId, BigDecimal amount, String department) {
}
