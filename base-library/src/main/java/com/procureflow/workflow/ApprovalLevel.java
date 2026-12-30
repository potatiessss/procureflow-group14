package com.procureflow.workflow;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** One step of an approval chain. Approver and escalation contact are a role (MANAGER, ADMIN) or a username. */
@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalLevel {

    @Column(nullable = false)
    private String approver;

    @Column(nullable = false)
    private int timeLimitHours;

    @Column(nullable = false)
    private String escalationContact;
}
