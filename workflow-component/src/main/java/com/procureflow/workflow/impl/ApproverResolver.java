package com.procureflow.workflow.impl;

import com.procureflow.workflow.ApprovalLevel;
import com.procureflow.workflow.ApprovalRequest;
import com.procureflow.workflow.Delegation;
import com.procureflow.workflow.impl.UserDirectory.UserAccount;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Finds who may decide a level (the included use case Resolve Approvers).
 * It applies active delegations and never lets requesters approve their own request.
 */
class ApproverResolver {

    private static final Set<String> APPROVER_ROLES = Set.of("MANAGER", "ADMIN");

    private final UserDirectory userDirectory;
    private final DelegationRepository delegationRepository;

    ApproverResolver(UserDirectory userDirectory, DelegationRepository delegationRepository) {
        this.userDirectory = userDirectory;
        this.delegationRepository = delegationRepository;
    }

    // True for the roles MANAGER and ADMIN, and for an active user who has one of them.
    boolean canApprove(String roleOrUsername) {
        return roleOrUsername != null
                && (APPROVER_ROLES.contains(roleOrUsername) || findActiveApprover(roleOrUsername).isPresent());
    }

    // The level's approver, or its escalation contact when only the requester could decide the level.
    String chooseAssignee(ApprovalLevel level, String requestedBy) {
        if (!canBeDecidedWithout(level.getApprover(), requestedBy)
                && canBeDecidedWithout(level.getEscalationContact(), requestedBy)) {
            return level.getEscalationContact();
        }
        return level.getApprover();
    }

    boolean canBeDecidedWithout(String roleOrUsername, String requestedBy) {
        if (APPROVER_ROLES.contains(roleOrUsername)) {
            return !userDirectory.findActiveUsernames(roleOrUsername).equals(List.of(requestedBy));
        }
        return !roleOrUsername.equals(requestedBy) && findActiveApprover(roleOrUsername).isPresent();
    }

    // The approver whose authority the user has: the user, someone who delegated to them, or nobody.
    Optional<String> findAuthority(String username, ApprovalRequest request, LocalDate today) {
        if (username.equals(request.getRequestedBy()) || findActiveApprover(username).isEmpty()) {
            return Optional.empty();
        }
        if (isAssignee(username, request.getAssignedTo())) {
            return Optional.of(username);
        }
        return delegationRepository.findByDelegateTo(username).stream()
                .filter(delegation -> delegation.overlaps(today, today))
                .map(Delegation::getApprover)
                .filter(approver -> !approver.equals(request.getRequestedBy()))
                .filter(approver -> isAssignee(approver, request.getAssignedTo()))
                .findFirst();
    }

    // Everyone who can decide the current level, including delegates.
    Set<String> findApprovers(ApprovalRequest request, LocalDate today) {
        String assignedTo = request.getAssignedTo();
        List<String> assignees = APPROVER_ROLES.contains(assignedTo)
                ? userDirectory.findActiveUsernames(assignedTo) : List.of(assignedTo);

        Set<String> approvers = new LinkedHashSet<>();
        for (String assignee : assignees) {
            approvers.add(assignee);
            delegationRepository.findByApprover(assignee).stream()
                    .filter(delegation -> delegation.overlaps(today, today))
                    .forEach(delegation -> approvers.add(delegation.getDelegateTo()));
        }
        approvers.removeIf(approver -> findAuthority(approver, request, today).isEmpty());
        return approvers;
    }

    // Module 4 sends alerts to a role, so a username is replaced by that user's role.
    String toRole(String roleOrUsername, String roleIfUnknown) {
        if (APPROVER_ROLES.contains(roleOrUsername)) {
            return roleOrUsername;
        }
        return userDirectory.findUser(roleOrUsername).map(UserAccount::role).orElse(roleIfUnknown);
    }

    boolean isKnownUser(String username) {
        return userDirectory.findUser(username).isPresent();
    }

    private boolean isAssignee(String username, String assignedTo) {
        return findActiveApprover(username)
                .filter(user -> user.username().equals(assignedTo) || user.role().equals(assignedTo))
                .isPresent();
    }

    private Optional<UserAccount> findActiveApprover(String username) {
        return userDirectory.findUser(username)
                .filter(user -> user.active() && APPROVER_ROLES.contains(user.role()));
    }
}
