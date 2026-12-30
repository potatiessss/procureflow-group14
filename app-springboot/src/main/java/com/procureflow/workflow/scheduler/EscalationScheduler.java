package com.procureflow.workflow.scheduler;

import com.procureflow.workflow.WorkflowService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** Checks every hour for approvals that need a reminder or are overdue (UC5.5). */
@Component
public class EscalationScheduler {

    private final WorkflowService workflowService;

    public EscalationScheduler(WorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void escalateOverdueApprovals() {
        workflowService.escalateOverdue(LocalDateTime.now());
    }
}
