package com.procureflow.workflow;

import java.util.List;

/** What one escalation check did. Requests that could not be escalated were reported to the administrators. */
public record EscalationSummary(
        List<String> remindedApprovers,
        List<Long> escalatedRequestIds,
        List<Long> notEscalatedRequestIds
) {
}
