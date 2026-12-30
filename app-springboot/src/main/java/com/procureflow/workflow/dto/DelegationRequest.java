package com.procureflow.workflow.dto;

import java.time.LocalDate;

public record DelegationRequest(String delegateTo, LocalDate startDate, LocalDate endDate, String reason) {
}
