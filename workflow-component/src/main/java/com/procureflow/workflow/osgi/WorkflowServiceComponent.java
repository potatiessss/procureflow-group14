package com.procureflow.workflow.osgi;

import com.procureflow.notification.NotificationService;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.EscalationSummary;
import com.procureflow.workflow.WorkflowService;
import com.procureflow.workflow.impl.ApprovalRuleRepository;
import com.procureflow.workflow.impl.DefaultApprovalRules;
import com.procureflow.workflow.impl.InMemoryApprovalRequestRepository;
import com.procureflow.workflow.impl.InMemoryApprovalRuleRepository;
import com.procureflow.workflow.impl.InMemoryDelegationRepository;
import com.procureflow.workflow.impl.WorkflowServiceImpl;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.logging.Logger;

/**
 * Publishes Module 5 as a WorkflowService in the OSGi service registry.
 * Every call goes to the same WorkflowServiceImpl that Spring Boot uses, with in-memory storage.
 * immediate = true keeps the component, and so its data, alive when no other bundle is using it.
 */
@Component(service = WorkflowService.class, immediate = true)
public class WorkflowServiceComponent implements WorkflowService {

    private static final Logger log = Logger.getLogger(WorkflowServiceComponent.class.getName());

    // Optional and dynamic: this bundle starts without Module 4 and uses it as soon as it appears.
    @Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
    volatile NotificationService notificationService;

    private WorkflowServiceImpl delegate;

    @Activate
    protected void activate() {
        ApprovalRuleRepository ruleRepository = new InMemoryApprovalRuleRepository();
        DefaultApprovalRules.addIfEmpty(ruleRepository);
        this.delegate = new WorkflowServiceImpl(
                new InMemoryApprovalRequestRepository(),
                ruleRepository,
                new InMemoryDelegationRepository(),
                new DemoUserDirectory(),
                new OptionalNotificationService(() -> notificationService),
                Clock.systemDefaultZone());
    }

    @Override
    public Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy) {
        return delegate.startApproval(requestType, referenceId, amount, department, requestedBy);
    }

    @Override
    public ApprovalStatus getStatus(Long approvalRequestId) {
        return delegate.getStatus(approvalRequestId);
    }

    @Override
    public void approve(Long approvalRequestId, String approver, String comment) {
        if (hasApprovalRequest(approvalRequestId)) {
            delegate.approve(approvalRequestId, approver, comment);
        }
    }

    @Override
    public void reject(Long approvalRequestId, String approver, String comment) {
        if (hasApprovalRequest(approvalRequestId)) {
            delegate.reject(approvalRequestId, approver, comment);
        }
    }

    // A record saved before this bundle started, such as Module 1's start-up demo vendor, has no approval request.
    private boolean hasApprovalRequest(Long approvalRequestId) {
        if (approvalRequestId == null) {
            log.warning("This record was saved before WorkflowService was available - no approval request to update");
            return false;
        }
        return true;
    }

    @Override
    public void requestChanges(Long approvalRequestId, String approver, String comment) {
        delegate.requestChanges(approvalRequestId, approver, comment);
    }

    @Override
    public List<ApprovalRequest> getPendingTasks(String approver) {
        return delegate.getPendingTasks(approver);
    }

    @Override
    public ApprovalRequest getApprovalRequest(Long approvalRequestId) {
        return delegate.getApprovalRequest(approvalRequestId);
    }

    @Override
    public Delegation delegate(String approver, String delegateTo, LocalDate startDate, LocalDate endDate, String reason) {
        return delegate.delegate(approver, delegateTo, startDate, endDate, reason);
    }

    @Override
    public EscalationSummary escalateOverdue(LocalDateTime asOf) {
        return delegate.escalateOverdue(asOf);
    }

    @Override
    public ApprovalRule saveApprovalRule(ApprovalRule rule, String admin) {
        return delegate.saveApprovalRule(rule, admin);
    }

    @Override
    public List<ApprovalRule> getApprovalRules() {
        return delegate.getApprovalRules();
    }
}
