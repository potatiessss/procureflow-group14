package com.procureflow.workflow.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.ApprovalRule;
import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.EscalationSummary;
import com.procureflow.workflow.exception.NotAuthorizedApproverException;
import com.procureflow.workflow.impl.UserDirectory.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("WorkflowServiceImpl Unit Tests")
class WorkflowServiceImplTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2027, 1, 4, 9, 0);
    private static final LocalDate TODAY = NOW.toLocalDate();
    private static final String REQUISITION = "PURCHASE_REQUISITION";

    private final Map<String, UserAccount> users = new LinkedHashMap<>();
    private InMemoryApprovalRuleRepository ruleRepository;
    private FakeNotificationService notifications;
    private WorkflowServiceImpl service;

    @BeforeEach
    void setUp() {
        addUser("officer1", "EMPLOYEE", true);
        addUser("manager1", "MANAGER", true);
        addUser("manager2", "MANAGER", true);
        addUser("admin1", "ADMIN", true);

        UserDirectory directory = new UserDirectory() {
            @Override
            public Optional<UserAccount> findUser(String username) {
                return Optional.ofNullable(users.get(username));
            }

            @Override
            public List<String> findActiveUsernames(String role) {
                return users.values().stream()
                        .filter(user -> user.active() && user.role().equals(role))
                        .map(UserAccount::username).toList();
            }
        };
        ruleRepository = new InMemoryApprovalRuleRepository();
        DefaultApprovalRules.addIfEmpty(ruleRepository);
        notifications = new FakeNotificationService();
        service = new WorkflowServiceImpl(new InMemoryApprovalRequestRepository(), ruleRepository,
                new InMemoryDelegationRepository(), directory, notifications,
                Clock.fixed(NOW.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    private void addUser(String username, String role, boolean active) {
        users.put(username, new UserAccount(username, role, active));
    }

    private Long submit(long referenceId, String amount) {
        return service.startApproval(REQUISITION, referenceId, new BigDecimal(amount), "IT", "officer1");
    }

    private ApprovalRule rule(String department, String min, String max, ApprovalLevel... levels) {
        return ApprovalRule.builder().requestType(REQUISITION).department(department)
                .minAmount(new BigDecimal(min)).maxAmount(max == null ? null : new BigDecimal(max))
                .active(true).levels(List.of(levels)).build();
    }

    private List<String> auditActions(Long id) {
        return notifications.getAuditTrail("APPROVAL_REQUEST", id).stream().map(AuditEntry::action).toList();
    }

    // ---------- UC5.1 ----------

    @Test
    @DisplayName("TC5.1-01 A valid department rule is saved and used for new requests")
    void savesDepartmentRule() {
        ApprovalRule saved = service.saveApprovalRule(rule("IT", "0", "1000", new ApprovalLevel("ADMIN", 48, "MANAGER")), "admin1");

        Long id = submit(1, "500");

        assertTrue(saved.getId() > 0);
        assertEquals("ADMIN", service.getApprovalRequest(id).getAssignedTo());
    }

    @Test
    @DisplayName("TC5.1-02 A time limit of 24 hours or less is refused")
    void refusesShortTimeLimit() {
        assertThrows(IllegalArgumentException.class, () ->
                service.saveApprovalRule(rule("IT", "0", "1000", new ApprovalLevel("MANAGER", 24, "ADMIN")), "admin1"));
    }

    @Test
    @DisplayName("TC5.1-03 An overlapping amount range is refused, but ranges that only touch are allowed")
    void refusesOverlappingRange() {
        ApprovalLevel level = new ApprovalLevel("MANAGER", 48, "ADMIN");
        service.saveApprovalRule(rule("IT", "0", "1000", level), "admin1");

        assertThrows(IllegalStateException.class, () -> service.saveApprovalRule(rule("it", "999", "2000", level), "admin1"));
        service.saveApprovalRule(rule("IT", "1000", "2000", level), "admin1");
    }

    @Test
    @DisplayName("TC5.1-04 Changing a rule does not affect a request already in progress")
    void ruleChangeKeepsRequestsInProgress() {
        Long id = submit(1, "8000");
        ApprovalRule large = ruleRepository.findAll().get(2);
        ApprovalRule changed = rule(null, "5000", null, new ApprovalLevel("MANAGER", 48, "ADMIN"));
        changed.setId(large.getId());
        service.saveApprovalRule(changed, "admin1");

        service.approve(id, "manager1", null);

        assertEquals(ApprovalStatus.PENDING, service.getStatus(id));
        assertEquals(2, service.getApprovalRequest(id).getCurrentLevel());
    }

    @Test
    @DisplayName("TC5.1-05 A level whose approver is an employee is refused")
    void refusesEmployeeAsApprover() {
        assertThrows(IllegalArgumentException.class, () ->
                service.saveApprovalRule(rule("IT", "0", "1000", new ApprovalLevel("officer1", 48, "ADMIN")), "admin1"));
    }

    // ---------- UC5.2 ----------

    @Test
    @DisplayName("TC5.2-01 A small amount needs only a manager")
    void smallAmountNeedsManagerOnly() {
        Long id = submit(1, "4999.99");

        service.approve(id, "manager1", "Within budget");

        assertEquals(ApprovalStatus.APPROVED, service.getStatus(id));
        assertEquals(List.of("SUBMITTED", "APPROVED"), auditActions(id));
        assertTrue(notifications.hasAlert("APPROVAL_REQUESTED", "MANAGER"));
        assertTrue(notifications.hasAlert("APPROVAL_APPROVED", "EMPLOYEE"));
    }

    @Test
    @DisplayName("TC5.2-02 An amount of exactly RM 5,000 needs a manager and then an administrator")
    void largeAmountNeedsAdminToo() {
        Long id = submit(1, "5000");

        service.approve(id, "manager1", null);
        assertEquals(ApprovalStatus.PENDING, service.getStatus(id));
        assertTrue(notifications.hasAlert("APPROVAL_REQUESTED", "ADMIN"));

        service.approve(id, "admin1", null);
        assertEquals(ApprovalStatus.APPROVED, service.getStatus(id));
        assertEquals(List.of("SUBMITTED", "LEVEL_APPROVED", "APPROVED"), auditActions(id));
    }

    @Test
    @DisplayName("TC5.2-03 Missing details, a negative amount or an unknown request type are refused")
    void refusesInvalidSubmission() {
        assertThrows(IllegalArgumentException.class, () -> service.startApproval("PAYMENT", 1L, BigDecimal.ONE, "IT", "officer1"));
        assertThrows(IllegalArgumentException.class, () -> service.startApproval(REQUISITION, null, BigDecimal.ONE, "IT", "officer1"));
        assertThrows(IllegalArgumentException.class, () -> submit(1, "-1"));
        assertThrows(IllegalArgumentException.class, () -> service.startApproval(REQUISITION, 1L, BigDecimal.ONE, "IT", " "));
    }

    @Test
    @DisplayName("TC5.2-04 With no matching rule the request is refused and the administrators are alerted")
    void alertsAdminWhenNoRuleMatches() {
        ruleRepository.findAll().forEach(rule -> rule.setActive(false));

        assertThrows(IllegalStateException.class, () -> submit(1, "100"));
        assertTrue(notifications.hasAlert("APPROVAL_RULE_MISSING", "ADMIN"));
    }

    @Test
    @DisplayName("TC5.2-05 When the requester is the only approver, the escalation contact replaces them")
    void requesterIsReplacedByEscalationContact() {
        users.remove("manager2");

        Long id = service.startApproval(REQUISITION, 1L, BigDecimal.TEN, "IT", "manager1");

        assertEquals("ADMIN", service.getApprovalRequest(id).getAssignedTo());
    }

    @Test
    @DisplayName("TC5.2-06 A record already waiting for approval cannot be submitted twice")
    void refusesDuplicateSubmission() {
        submit(1, "100");
        assertThrows(IllegalStateException.class, () -> submit(1, "100"));
    }

    // ---------- UC5.3 ----------

    @Test
    @DisplayName("TC5.3-01 Rejecting needs a reason and ends the request")
    void rejectNeedsReason() {
        Long id = submit(1, "100");

        assertThrows(IllegalArgumentException.class, () -> service.reject(id, "manager1", " "));
        assertEquals(ApprovalStatus.PENDING, service.getStatus(id));

        service.reject(id, "manager1", "Over budget");
        assertEquals(ApprovalStatus.REJECTED, service.getStatus(id));
        assertThrows(IllegalStateException.class, () -> service.approve(id, "manager1", null));
    }

    @Test
    @DisplayName("TC5.3-02 A request sent back keeps its ID and is matched again when resubmitted")
    void resubmitsAfterChanges() {
        Long id = submit(1, "8000");
        service.approve(id, "manager1", null);
        service.requestChanges(id, "admin1", "Attach the quotation");
        assertEquals(ApprovalStatus.CHANGES_REQUESTED, service.getStatus(id));

        assertEquals(id, submit(1, "900"));

        ApprovalRequest request = service.getApprovalRequest(id);
        assertEquals(1, request.getCurrentLevel());
        assertEquals(1, request.getLevels().size());
    }

    @Test
    @DisplayName("TC5.3-03 Only the assigned approver can decide, and never the requester")
    void refusesUnauthorizedDecisions() {
        Long id = submit(1, "100");
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(id, "admin1", null));
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(id, "officer1", null));
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(id, "stranger", null));

        Long own = service.startApproval(REQUISITION, 2L, BigDecimal.TEN, "IT", "manager1");
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(own, "manager1", null));
        assertEquals(List.of(id), service.getPendingTasks("manager1").stream().map(ApprovalRequest::getId).toList());
    }

    @Test
    @DisplayName("TC5.3-04 Module 1 can approve a vendor with an account outside the user directory")
    void vendorModuleChecksItsOwnRole() {
        Long id = service.startApproval("VENDOR_ONBOARDING", 7L, BigDecimal.ZERO, "PROCUREMENT", "gogo-demo");

        service.approve(id, "gogo-demo", "Vendor onboarding approved");

        assertEquals(ApprovalStatus.APPROVED, service.getStatus(id));
    }

    @Test
    @DisplayName("TC5.3-05 An unknown approval request ID is reported as not found")
    void unknownRequestIsNotFound() {
        assertThrows(NoSuchElementException.class, () -> service.getStatus(99L));
    }

    // ---------- UC5.4 ----------

    @Test
    @DisplayName("TC5.4-01 A delegate decides during the period and the audit entry names both people")
    void delegateDecidesForApprover() {
        Long id = submit(1, "100");
        assertTrue(service.getPendingTasks("admin1").isEmpty());

        service.delegate("manager1", "admin1", TODAY, TODAY.plusDays(3), "Annual leave");
        assertEquals(1, service.getPendingTasks("admin1").size());
        service.approve(id, "admin1", null);

        AuditEntry entry = notifications.getAuditTrail("APPROVAL_REQUEST", id).get(1);
        assertEquals("admin1", entry.actor());
        assertTrue(entry.detail().contains("on behalf of manager1"));
    }

    @Test
    @DisplayName("TC5.4-02 A delegation that has not started gives no authority")
    void futureDelegationIsNotActive() {
        submit(1, "100");
        service.delegate("manager1", "admin1", TODAY.plusDays(1), TODAY.plusDays(3), "Annual leave");
        assertTrue(service.getPendingTasks("admin1").isEmpty());
    }

    @Test
    @DisplayName("TC5.4-03 Wrong dates, self-delegation and an employee delegate are refused")
    void refusesInvalidDelegation() {
        addUser("manager3", "MANAGER", false);
        assertThrows(IllegalArgumentException.class, () -> service.delegate("manager1", "admin1", TODAY, TODAY.minusDays(1), "Leave"));
        assertThrows(IllegalArgumentException.class, () -> service.delegate("manager1", "admin1", TODAY.minusDays(5), TODAY.minusDays(1), "Leave"));
        assertThrows(IllegalArgumentException.class, () -> service.delegate("manager1", "manager1", TODAY, TODAY, "Leave"));
        assertThrows(IllegalArgumentException.class, () -> service.delegate("manager1", "officer1", TODAY, TODAY, "Leave"));
        assertThrows(IllegalArgumentException.class, () -> service.delegate("manager1", "manager3", TODAY, TODAY, "Leave"));
    }

    @Test
    @DisplayName("TC5.4-04 Overlapping and chained delegations are refused")
    void refusesOverlappingAndChainedDelegation() {
        service.delegate("manager1", "manager2", TODAY, TODAY.plusDays(3), "Leave");

        assertThrows(IllegalStateException.class, () -> service.delegate("manager1", "admin1", TODAY.plusDays(3), TODAY.plusDays(5), "Leave"));
        assertThrows(IllegalStateException.class, () -> service.delegate("manager2", "admin1", TODAY, TODAY, "Leave"));
        assertThrows(IllegalStateException.class, () -> service.delegate("admin1", "manager1", TODAY, TODAY, "Leave"));
        service.delegate("manager1", "admin1", TODAY.plusDays(4), TODAY.plusDays(5), "Leave");
    }

    @Test
    @DisplayName("TC5.4-05 A requester's own delegate cannot use the requester's authority")
    void delegateCannotApproveForRequester() {
        Long id = service.startApproval(REQUISITION, 1L, BigDecimal.TEN, "IT", "manager1");
        service.delegate("manager1", "admin1", TODAY, TODAY, "Leave");
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(id, "admin1", null));
    }

    // ---------- UC5.5 ----------

    @Test
    @DisplayName("TC5.5-01 Approvers are reminded after 24 hours, before the level is escalated")
    void remindsAfter24Hours() {
        submit(1, "100");
        assertTrue(service.escalateOverdue(NOW.plusHours(24)).remindedApprovers().isEmpty());

        EscalationSummary summary = service.escalateOverdue(NOW.plusHours(25));

        assertEquals(List.of("manager1", "manager2"), summary.remindedApprovers());
        assertTrue(summary.escalatedRequestIds().isEmpty());
    }

    @Test
    @DisplayName("TC5.5-02 An overdue level moves to the administrator, who can then decide it")
    void escalatesToAdmin() {
        Long id = submit(1, "100");

        EscalationSummary summary = service.escalateOverdue(NOW.plusHours(49));

        assertEquals(List.of(id), summary.escalatedRequestIds());
        assertTrue(notifications.hasAlert("APPROVAL_ESCALATED", "ADMIN"));
        assertThrows(NotAuthorizedApproverException.class, () -> service.approve(id, "manager1", null));
        service.approve(id, "admin1", null);
        assertEquals(List.of("SUBMITTED", "ESCALATED", "APPROVED"), auditActions(id));
    }

    @Test
    @DisplayName("TC5.5-03 A level is escalated only once, then the administrators are alerted once per time limit")
    void escalatesOnlyOnce() {
        Long id = submit(1, "100");
        service.escalateOverdue(NOW.plusHours(49));

        assertEquals(List.of(id), service.escalateOverdue(NOW.plusHours(98)).notEscalatedRequestIds());
        assertTrue(service.escalateOverdue(NOW.plusHours(99)).notEscalatedRequestIds().isEmpty());
        assertTrue(notifications.hasAlert("APPROVAL_OVERDUE", "ADMIN"));
    }

    @Test
    @DisplayName("TC5.5-04 A request is not escalated to the person who submitted it")
    void doesNotEscalateToRequester() {
        Long id = service.startApproval(REQUISITION, 1L, BigDecimal.TEN, "IT", "admin1");

        EscalationSummary summary = service.escalateOverdue(NOW.plusHours(49));

        assertEquals(List.of(id), summary.notEscalatedRequestIds());
        assertEquals("MANAGER", service.getApprovalRequest(id).getAssignedTo());
    }

    @Test
    @DisplayName("TC5.5-05 Nothing happens when no request is waiting or overdue")
    void nothingOverdue() {
        Long id = submit(1, "100");
        service.approve(id, "manager1", null);

        EscalationSummary summary = service.escalateOverdue(NOW.plusDays(30));

        assertTrue(summary.remindedApprovers().isEmpty() && summary.escalatedRequestIds().isEmpty());
        assertFalse(notifications.hasAlert("APPROVAL_OVERDUE", "ADMIN"));
    }
}
