package com.procureflow.workflow.controller;

import com.procureflow.notification.NotificationService;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.EscalationSummary;
import com.procureflow.workflow.WorkflowService;
import com.procureflow.workflow.dto.ApprovalResponse;
import com.procureflow.workflow.dto.ApprovalRuleRequest;
import com.procureflow.workflow.dto.DecisionRequest;
import com.procureflow.workflow.dto.DelegationRequest;
import com.procureflow.workflow.dto.SubmitApprovalRequest;
import com.procureflow.workflow.exception.NotAuthorizedApproverException;
import com.workflow.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/approvals")
@Tag(name = "Approvals", description = "Module 5 - Workflow & Approval Engine")
@SecurityRequirement(name = "bearerAuth")
public class ApprovalController {

    private static final String REQUISITION = "PURCHASE_REQUISITION";

    private final WorkflowService workflowService;
    private final NotificationService notificationService;

    public ApprovalController(WorkflowService workflowService, NotificationService notificationService) {
        this.workflowService = workflowService;
        this.notificationService = notificationService;
    }

    @GetMapping("/rules")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List every approval rule (UC5.1)")
    public List<ApprovalRule> listRules() {
        return workflowService.getApprovalRules();
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add an approval rule for a request type, department and amount range (UC5.1)")
    public ApprovalRule addRule(@RequestBody ApprovalRuleRequest request, Authentication authentication) {
        return workflowService.saveApprovalRule(request.toRule(null), authentication.getName());
    }

    @PutMapping("/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Change a rule, or switch it off with active = false (UC5.1)")
    public ApprovalRule updateRule(@PathVariable Long id, @RequestBody ApprovalRuleRequest request,
                                   Authentication authentication) {
        return workflowService.saveApprovalRule(request.toRule(id), authentication.getName());
    }

    // Vendors are submitted by Module 1 itself, so this endpoint only accepts purchase requisitions.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Submit a purchase requisition for approval, normally called by Module 2 (UC5.2)")
    public ApprovalResponse submit(@RequestBody SubmitApprovalRequest request, Authentication authentication) {
        Long id = workflowService.startApproval(REQUISITION, request.requisitionId(), request.amount(),
                request.department(), authentication.getName());
        return toResponse(id);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "List the requests I can decide now, including those delegated to me (UC5.3)")
    public List<ApprovalResponse> listPending(Authentication authentication) {
        return workflowService.getPendingTasks(authentication.getName()).stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Show a request with its earlier decisions. Employees can only open their own (UC5.3)")
    public ApprovalResponse getRequest(@PathVariable Long id, Authentication authentication) {
        ApprovalRequest request = workflowService.getApprovalRequest(id);
        boolean isApprover = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MANAGER")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
        if (!isApprover && !request.getRequestedBy().equals(authentication.getName())) {
            throw new AccessDeniedException("Employees can only open their own requests");
        }
        return toResponse(request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Approve the current level (UC5.3)")
    public ApprovalResponse approve(@PathVariable Long id, @RequestBody DecisionRequest decision,
                                    Authentication authentication) {
        workflowService.approve(id, authentication.getName(), decision.comment());
        return toResponse(id);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Reject the request. The comment is required (UC5.3)")
    public ApprovalResponse reject(@PathVariable Long id, @RequestBody DecisionRequest decision,
                                   Authentication authentication) {
        workflowService.reject(id, authentication.getName(), decision.comment());
        return toResponse(id);
    }

    @PostMapping("/{id}/request-changes")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Send the request back to the requester. The comment is required (UC5.3)")
    public ApprovalResponse requestChanges(@PathVariable Long id, @RequestBody DecisionRequest decision,
                                           Authentication authentication) {
        workflowService.requestChanges(id, authentication.getName(), decision.comment());
        return toResponse(id);
    }

    @PostMapping("/delegations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Let another manager or administrator decide my approvals for a period (UC5.4)")
    public Delegation delegate(@RequestBody DelegationRequest request, Authentication authentication) {
        return workflowService.delegate(authentication.getName(), request.delegateTo(),
                request.startDate(), request.endDate(), request.reason());
    }

    @PostMapping("/escalations")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Run the hourly overdue check now, or as if it were the asOf time (UC5.5)")
    public EscalationSummary escalate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime asOf) {
        return workflowService.escalateOverdue(asOf == null ? LocalDateTime.now() : asOf);
    }

    @ExceptionHandler(NotAuthorizedApproverException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ApiResponse<Void> handleNotAuthorized(NotAuthorizedApproverException ex) {
        return ApiResponse.error(ex.getMessage());
    }

    private ApprovalResponse toResponse(Long id) {
        return toResponse(workflowService.getApprovalRequest(id));
    }

    private ApprovalResponse toResponse(ApprovalRequest request) {
        return ApprovalResponse.from(request, notificationService.getAuditTrail("APPROVAL_REQUEST", request.getId()));
    }
}
