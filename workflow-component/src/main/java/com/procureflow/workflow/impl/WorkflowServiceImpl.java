package com.procureflow.workflow.impl;

import com.procureflow.notification.NotificationService;
import com.procureflow.notification.PendingTask;
import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.EscalationSummary;
import com.procureflow.workflow.WorkflowService;
import com.procureflow.workflow.exception.NotAuthorizedApproverException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Module 5's implementation of {@link WorkflowService}, extended from the base app's approval workflow.
 * No Spring, no OSGi: storage, users, Module 4 and the clock are all passed in through the constructor.
 */
public class WorkflowServiceImpl implements WorkflowService {

    private static final String AUDIT_REQUEST = "APPROVAL_REQUEST";
    private static final String AUDIT_RULE = "APPROVAL_RULE";
    private static final String AUDIT_DELEGATION = "DELEGATION";
    private static final String SYSTEM = "SYSTEM";
    private static final String ADMIN = "ADMIN";
    private static final String EMPLOYEE = "EMPLOYEE";

    private final ApprovalRequestRepository requestRepository;
    private final ApprovalRuleRepository ruleRepository;
    private final DelegationRepository delegationRepository;
    private final NotificationService notificationService;
    private final Clock clock;
    private final ApproverResolver approverResolver;
    private final ApprovalRuleValidator ruleValidator;

    public WorkflowServiceImpl(ApprovalRequestRepository requestRepository,
                               ApprovalRuleRepository ruleRepository,
                               DelegationRepository delegationRepository,
                               UserDirectory userDirectory,
                               NotificationService notificationService,
                               Clock clock) {
        this.requestRepository = requestRepository;
        this.ruleRepository = ruleRepository;
        this.delegationRepository = delegationRepository;
        this.notificationService = notificationService;
        this.clock = clock;
        this.approverResolver = new ApproverResolver(userDirectory, delegationRepository);
        this.ruleValidator = new ApprovalRuleValidator(approverResolver);
    }

    // ---------- UC5.1 Configure Approval Rules ----------

    @Override
    public ApprovalRule saveApprovalRule(ApprovalRule rule, String admin) {
        if (rule == null) {
            throw new IllegalArgumentException("The approval rule is required");
        }
        requireText(admin, "Administrator");
        if (rule.getId() != null && ruleRepository.findById(rule.getId()).isEmpty()) {
            throw new NoSuchElementException("Approval rule " + rule.getId() + " was not found");
        }
        if (rule.getDepartment() != null && rule.getDepartment().isBlank()) {
            rule.setDepartment(null);
        }
        ruleValidator.validate(rule, ruleRepository.findAll());

        boolean isNew = rule.getId() == null;
        ApprovalRule saved = ruleRepository.save(rule);
        notificationService.recordAudit(AUDIT_RULE, saved.getId(), isNew ? "CREATED" : "UPDATED", admin,
                saved.getRequestType() + ", " + saved.getLevels().size() + " level(s), "
                        + (saved.isActive() ? "active" : "inactive"));
        return saved;
    }

    @Override
    public List<ApprovalRule> getApprovalRules() {
        return ruleRepository.findAll();
    }

    // ---------- UC5.2 Submit for Approval ----------

    @Override
    public Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy) {
        ApprovalRuleValidator.requireRequestType(requestType);
        if (referenceId == null) {
            throw new IllegalArgumentException("The record ID is required");
        }
        if (amount == null || amount.signum() < 0) {
            throw new IllegalArgumentException("The amount must be 0 or more");
        }
        requireText(requestedBy, "Requester");

        ApprovalRequest request = findRequestToReuse(requestType, referenceId);
        ApprovalRule rule = findRule(requestType, amount, department);
        boolean resubmitted = request.getId() != null;

        request.setAmount(amount);
        request.setDepartment(department);
        request.setRequestedBy(requestedBy);
        request.setStatus(ApprovalStatus.PENDING);
        request.setLevels(new ArrayList<>(rule.getLevels()));
        assignLevel(request, 1);
        request = requestRepository.save(request);

        audit(request, resubmitted ? "RESUBMITTED" : "SUBMITTED", requestedBy,
                describe(request) + ", amount " + amount + ", " + rule.getLevels().size() + " level(s)");
        alertAssignee(request);
        return request.getId();
    }

    // A record sent back for changes keeps its approval request id when it is submitted again.
    private ApprovalRequest findRequestToReuse(String requestType, Long referenceId) {
        for (ApprovalRequest existing : requestRepository.findByReference(requestType, referenceId)) {
            if (existing.getStatus() == ApprovalStatus.PENDING) {
                throw new IllegalStateException(describe(existing) + " is already waiting for approval");
            }
            if (existing.getStatus() == ApprovalStatus.CHANGES_REQUESTED) {
                return existing;
            }
        }
        return ApprovalRequest.builder().requestType(requestType).referenceId(referenceId).build();
    }

    // A rule for the department is used before a rule for any department.
    private ApprovalRule findRule(String requestType, BigDecimal amount, String department) {
        List<ApprovalRule> matching = ruleRepository.findAll().stream()
                .filter(rule -> rule.isActive() && rule.getRequestType().equals(requestType))
                .filter(rule -> amount.compareTo(rule.getMinAmount()) >= 0
                        && (rule.getMaxAmount() == null || amount.compareTo(rule.getMaxAmount()) < 0))
                .toList();
        return matching.stream()
                .filter(rule -> rule.getDepartment() != null && rule.getDepartment().equalsIgnoreCase(department))
                .findFirst()
                .or(() -> matching.stream().filter(rule -> rule.getDepartment() == null).findFirst())
                .orElseThrow(() -> {
                    String problem = "No approval rule matches " + requestType + " of amount " + amount;
                    notificationService.sendAlert("APPROVAL_RULE_MISSING", ADMIN, problem + ". Please add a rule.");
                    return new IllegalStateException(problem);
                });
    }

    private void assignLevel(ApprovalRequest request, int levelNumber) {
        LocalDateTime now = LocalDateTime.now(clock);
        request.setCurrentLevel(levelNumber);
        ApprovalLevel level = request.currentLevelRule();
        request.setAssignedTo(approverResolver.chooseAssignee(level, request.getRequestedBy()));
        request.setLevelStartedAt(now);
        request.setDueAt(now.plusHours(level.getTimeLimitHours()));
        request.setEscalated(false);
    }

    // ---------- UC5.3 Process Approval Decision ----------

    @Override
    public List<ApprovalRequest> getPendingTasks(String approver) {
        requireText(approver, "Approver");
        LocalDate today = LocalDate.now(clock);
        return requestRepository.findPending().stream()
                .filter(request -> approverResolver.findAuthority(approver, request, today).isPresent())
                .toList();
    }

    @Override
    public ApprovalRequest getApprovalRequest(Long approvalRequestId) {
        if (approvalRequestId == null) {
            throw new IllegalArgumentException("The approval request ID is required");
        }
        return requestRepository.findById(approvalRequestId)
                .orElseThrow(() -> new NoSuchElementException("Approval request " + approvalRequestId + " was not found"));
    }

    @Override
    public ApprovalStatus getStatus(Long approvalRequestId) {
        return getApprovalRequest(approvalRequestId).getStatus();
    }

    @Override
    public void approve(Long approvalRequestId, String approver, String comment) {
        ApprovalRequest request = getApprovalRequest(approvalRequestId);
        String authority = requireAuthority(request, approver);
        String detail = decisionDetail(request, approver, authority, comment);

        if (request.isLastLevel()) {
            finish(request, ApprovalStatus.APPROVED, approver, detail);
            return;
        }
        assignLevel(request, request.getCurrentLevel() + 1);
        request = requestRepository.save(request);
        // Not APPROVED, because Module 4 counts that action as the end of the request.
        audit(request, "LEVEL_APPROVED", approver, detail);
        alertAssignee(request);
    }

    @Override
    public void reject(Long approvalRequestId, String approver, String comment) {
        decideWithReason(approvalRequestId, approver, comment, ApprovalStatus.REJECTED);
    }

    @Override
    public void requestChanges(Long approvalRequestId, String approver, String comment) {
        decideWithReason(approvalRequestId, approver, comment, ApprovalStatus.CHANGES_REQUESTED);
    }

    private void decideWithReason(Long approvalRequestId, String approver, String reason, ApprovalStatus status) {
        ApprovalRequest request = getApprovalRequest(approvalRequestId);
        String authority = requireAuthority(request, approver);
        requireText(reason, "A reason");
        finish(request, status, approver, decisionDetail(request, approver, authority, reason));
    }

    private void finish(ApprovalRequest request, ApprovalStatus status, String approver, String detail) {
        request.setStatus(status);
        request.setAssignedTo(null);
        request.setDueAt(null);
        request = requestRepository.save(request);
        audit(request, status.name(), approver, detail);
        notificationService.sendAlert("APPROVAL_" + status, approverResolver.toRole(request.getRequestedBy(), EMPLOYEE),
                describe(request) + " submitted by " + request.getRequestedBy() + " is now " + status);
    }

    // Returns the approver whose authority is used, or refuses the decision before anything changes.
    private String requireAuthority(ApprovalRequest request, String approver) {
        requireText(approver, "Approver");
        if (request.getStatus() != ApprovalStatus.PENDING) {
            throw new IllegalStateException("Approval request " + request.getId() + " is already " + request.getStatus());
        }
        // Module 1 checks the manager role before it calls this module, so an account that is not
        // in the user directory (for example gogo-demo in the OSGi shell) is accepted from it only.
        if (request.getRequestType().equals(ApprovalRuleValidator.VENDOR_ONBOARDING)
                && !approverResolver.isKnownUser(approver)) {
            return approver;
        }
        if (approver.equals(request.getRequestedBy())) {
            throw new NotAuthorizedApproverException(approver, request.getId(), "requesters cannot decide their own request");
        }
        return approverResolver.findAuthority(approver, request, LocalDate.now(clock))
                .orElseThrow(() -> new NotAuthorizedApproverException(approver, request.getId(),
                        "level " + request.getCurrentLevel() + " is assigned to " + request.getAssignedTo()));
    }

    private String decisionDetail(ApprovalRequest request, String approver, String authority, String comment) {
        String detail = "Level " + request.getCurrentLevel() + " of " + request.getLevels().size();
        if (!authority.equals(approver)) {
            detail += ", on behalf of " + authority;
        }
        return comment == null || comment.isBlank() ? detail : detail + ": " + comment;
    }

    // ---------- UC5.4 Delegate Approval Authority ----------

    @Override
    public Delegation delegate(String approver, String delegateTo, LocalDate startDate, LocalDate endDate, String reason) {
        requireText(approver, "Approver");
        requireText(delegateTo, "Delegate");
        requireText(reason, "A reason");
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("The end date must be on or after the start date");
        }
        if (endDate.isBefore(LocalDate.now(clock))) {
            throw new IllegalArgumentException("The end date must not be in the past");
        }
        if (approver.equals(delegateTo)) {
            throw new IllegalArgumentException("Approvers cannot delegate to themselves");
        }
        requireApproverAccount(approver);
        requireApproverAccount(delegateTo);
        if (hasOverlap(delegationRepository.findByApprover(approver), startDate, endDate)) {
            throw new IllegalStateException(approver + " already has a delegation in this period");
        }
        if (hasOverlap(delegationRepository.findByApprover(delegateTo), startDate, endDate)
                || hasOverlap(delegationRepository.findByDelegateTo(approver), startDate, endDate)) {
            throw new IllegalStateException("A task cannot be delegated twice: " + delegateTo
                    + " has delegated their authority, or " + approver + " is already a delegate, in this period");
        }

        Delegation delegation = delegationRepository.save(Delegation.builder()
                .approver(approver)
                .delegateTo(delegateTo)
                .startDate(startDate)
                .endDate(endDate)
                .reason(reason)
                .build());
        String period = approver + " delegated approvals to " + delegateTo + " from " + startDate + " to " + endDate;
        notificationService.recordAudit(AUDIT_DELEGATION, delegation.getId(), "CREATED", approver, period + ": " + reason);
        notificationService.sendAlert("APPROVAL_DELEGATED", approverResolver.toRole(delegateTo, ADMIN), period);
        return delegation;
    }

    private void requireApproverAccount(String username) {
        if (!approverResolver.isKnownUser(username) || !approverResolver.canApprove(username)) {
            throw new IllegalArgumentException(username + " is not an active manager or administrator");
        }
    }

    private boolean hasOverlap(List<Delegation> delegations, LocalDate startDate, LocalDate endDate) {
        return delegations.stream().anyMatch(delegation -> delegation.overlaps(startDate, endDate));
    }

    // ---------- UC5.5 Escalate Overdue Approval ----------

    @Override
    public EscalationSummary escalateOverdue(LocalDateTime asOf) {
        Objects.requireNonNull(asOf, "asOf");
        List<ApprovalRequest> pending = requestRepository.findPending();
        List<String> reminded = remindApprovers(pending, asOf);

        List<Long> escalated = new ArrayList<>();
        List<Long> notEscalated = new ArrayList<>();
        for (ApprovalRequest request : pending) {
            if (request.getDueAt().isBefore(asOf)) {
                (escalate(request, asOf) ? escalated : notEscalated).add(request.getId());
            }
        }
        return new EscalationSummary(reminded, escalated, notEscalated);
    }

    private List<String> remindApprovers(List<ApprovalRequest> pending, LocalDateTime asOf) {
        Map<String, List<PendingTask>> tasksByApprover = new LinkedHashMap<>();
        for (ApprovalRequest request : pending) {
            if (request.getLevelStartedAt().plusHours(ApprovalRuleValidator.REMINDER_AFTER_HOURS).isBefore(asOf)) {
                PendingTask task = new PendingTask(request.getId(), request.getRequestType(),
                        request.getReferenceId(), request.getLevelStartedAt());
                approverResolver.findApprovers(request, asOf.toLocalDate()).forEach(approver ->
                        tasksByApprover.computeIfAbsent(approver, key -> new ArrayList<>()).add(task));
            }
        }
        // Module 4 reminds each approver about the same task only once a day.
        tasksByApprover.forEach(notificationService::sendReminder);
        return List.copyOf(tasksByApprover.keySet());
    }

    // Returns false when nobody higher can take the level. The administrators are alerted instead.
    private boolean escalate(ApprovalRequest request, LocalDateTime asOf) {
        ApprovalLevel level = request.currentLevelRule();
        String previous = request.getAssignedTo();
        String contact = level.getEscalationContact();
        boolean canEscalate = !request.isEscalated()
                && !contact.equals(previous)
                && approverResolver.canBeDecidedWithout(contact, request.getRequestedBy());

        // The new limit also stops the hourly check from sending the same alert every hour.
        request.setDueAt(asOf.plusHours(level.getTimeLimitHours()));
        if (!canEscalate) {
            requestRepository.save(request);
            notificationService.sendAlert("APPROVAL_OVERDUE", ADMIN,
                    describe(request) + " is overdue and cannot be escalated further. It is waiting for " + previous);
            return false;
        }

        request.setAssignedTo(contact);
        request.setLevelStartedAt(asOf);
        request.setEscalated(true);
        request = requestRepository.save(request);

        String message = describe(request) + " was escalated from " + previous + " to " + contact;
        audit(request, "ESCALATED", SYSTEM, "Level " + request.getCurrentLevel() + ": " + previous + " to " + contact);
        List.of(approverResolver.toRole(contact, ADMIN), approverResolver.toRole(previous, ADMIN),
                        approverResolver.toRole(request.getRequestedBy(), EMPLOYEE)).stream()
                .distinct()
                .forEach(role -> notificationService.sendAlert("APPROVAL_ESCALATED", role, message));
        return true;
    }

    // ---------- Shared ----------

    private void audit(ApprovalRequest request, String action, String actor, String detail) {
        notificationService.recordAudit(AUDIT_REQUEST, request.getId(), action, actor, detail);
    }

    private void alertAssignee(ApprovalRequest request) {
        notificationService.sendAlert("APPROVAL_REQUESTED", approverResolver.toRole(request.getAssignedTo(), ADMIN),
                describe(request) + " needs approval from " + request.getAssignedTo()
                        + " (level " + request.getCurrentLevel() + " of " + request.getLevels().size() + ")");
    }

    private String describe(ApprovalRequest request) {
        return request.getRequestType() + " #" + request.getReferenceId();
    }

    private static void requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required");
        }
    }
}
