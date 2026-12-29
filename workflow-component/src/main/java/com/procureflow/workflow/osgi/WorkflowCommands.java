package com.procureflow.workflow.osgi;

import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.EscalationSummary;
import com.procureflow.workflow.WorkflowService;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/** Gogo shell commands for Module 5, for example workflow:pending manager1. */
@Component(service = WorkflowCommands.class, property = {
        "osgi.command.scope=workflow",
        "osgi.command.function=rules",
        "osgi.command.function=addrule",
        "osgi.command.function=submit",
        "osgi.command.function=pending",
        "osgi.command.function=status",
        "osgi.command.function=approve",
        "osgi.command.function=reject",
        "osgi.command.function=changes",
        "osgi.command.function=delegate",
        "osgi.command.function=escalate"
})
public class WorkflowCommands {

    private static final String REQUEST_TYPE = "PURCHASE_REQUISITION";
    private static final int TIME_LIMIT_HOURS = 48;

    @Reference
    private WorkflowService workflowService;

    // workflow:rules
    public void rules() {
        for (ApprovalRule rule : workflowService.getApprovalRules()) {
            String department = rule.getDepartment() == null ? "any department" : rule.getDepartment();
            String maximum = rule.getMaxAmount() == null ? "no limit" : "below " + rule.getMaxAmount();
            String chain = rule.getLevels().stream().map(ApprovalLevel::getApprover).collect(Collectors.joining(" -> "));
            System.out.printf("%d  %-20s  %-14s  from %s, %s  %s  %s%n", rule.getId(), rule.getRequestType(),
                    department, rule.getMinAmount(), maximum, chain, rule.isActive() ? "ACTIVE" : "INACTIVE");
        }
    }

    // workflow:addrule <department> <minAmount> <maxAmount> <approver> [<approver> ...]
    public void addrule(String department, String minAmount, String maxAmount, String... approvers) {
        List<ApprovalLevel> levels = List.of(approvers).stream()
                .map(approver -> new ApprovalLevel(approver, TIME_LIMIT_HOURS, "ADMIN"))
                .toList();
        ApprovalRule saved = workflowService.saveApprovalRule(ApprovalRule.builder()
                .requestType(REQUEST_TYPE)
                .department(department)
                .minAmount(new BigDecimal(minAmount))
                .maxAmount(new BigDecimal(maxAmount))
                .active(true)
                .levels(levels)
                .build(), "admin1");
        System.out.println("Rule " + saved.getId() + " saved for " + department);
    }

    // workflow:submit <requisitionId> <amount> <department> <requester>
    public void submit(long requisitionId, String amount, String department, String requester) {
        print(workflowService.startApproval(REQUEST_TYPE, requisitionId, new BigDecimal(amount), department, requester));
    }

    // workflow:pending <approver>
    public void pending(String approver) {
        List<ApprovalRequest> tasks = workflowService.getPendingTasks(approver);
        if (tasks.isEmpty()) {
            System.out.println("No pending approvals for " + approver);
        }
        tasks.forEach(this::print);
    }

    // workflow:status <approvalRequestId>
    public void status(long approvalRequestId) {
        print(approvalRequestId);
    }

    // workflow:approve <approvalRequestId> <approver>
    public void approve(long approvalRequestId, String approver) {
        workflowService.approve(approvalRequestId, approver, "Approved in the Gogo shell");
        print(approvalRequestId);
    }

    // workflow:reject <approvalRequestId> <approver> <reason>
    public void reject(long approvalRequestId, String approver, String... reason) {
        workflowService.reject(approvalRequestId, approver, String.join(" ", reason));
        print(approvalRequestId);
    }

    // workflow:changes <approvalRequestId> <approver> <reason>
    public void changes(long approvalRequestId, String approver, String... reason) {
        workflowService.requestChanges(approvalRequestId, approver, String.join(" ", reason));
        print(approvalRequestId);
    }

    // workflow:delegate <approver> <delegateTo> <days> <reason>, starting today
    public void delegate(String approver, String delegateTo, int days, String... reason) {
        LocalDate today = LocalDate.now();
        Delegation delegation = workflowService.delegate(
                approver, delegateTo, today, today.plusDays(days), String.join(" ", reason));
        System.out.println(delegation.getApprover() + " delegated approvals to " + delegation.getDelegateTo()
                + " until " + delegation.getEndDate());
    }

    // workflow:escalate <hours>, runs the check as if that many hours had passed
    public void escalate(int hours) {
        EscalationSummary summary = workflowService.escalateOverdue(LocalDateTime.now().plusHours(hours));
        System.out.println("Reminded: " + summary.remindedApprovers());
        System.out.println("Escalated requests: " + summary.escalatedRequestIds());
        System.out.println("Overdue, administrators alerted: " + summary.notEscalatedRequestIds());
    }

    private void print(Long approvalRequestId) {
        print(workflowService.getApprovalRequest(approvalRequestId));
    }

    private void print(ApprovalRequest request) {
        String waitingFor = request.getAssignedTo() == null ? "" : ", waiting for " + request.getAssignedTo();
        System.out.printf("%d  %s #%d  amount %s  %s  level %d of %d%s%n", request.getId(), request.getRequestType(),
                request.getReferenceId(), request.getAmount(), request.getStatus(), request.getCurrentLevel(),
                request.getLevels().size(), waitingFor);
    }
}
