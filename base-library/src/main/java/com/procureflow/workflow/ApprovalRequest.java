package com.procureflow.workflow;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * One request going through its approval chain. The levels are copied from the rule,
 * so a later change to the rule does not affect a request already in progress.
 */
@Entity
@Table(name = "approval_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Stops two approvers from deciding the same level at the same moment.
    @Version
    private Long version;

    @Column(nullable = false)
    private String requestType;

    @Column(nullable = false)
    private Long referenceId;

    @Column(nullable = false)
    private BigDecimal amount;

    private String department;

    @Column(nullable = false)
    private String requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApprovalStatus status;

    // Starts at 1.
    private int currentLevel;

    // The role or username that must decide the current level.
    private String assignedTo;

    private LocalDateTime levelStartedAt;

    private LocalDateTime dueAt;

    private boolean escalated;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "approval_request_levels", joinColumns = @JoinColumn(name = "approval_request_id"))
    @OrderColumn(name = "level_index")
    private List<ApprovalLevel> levels;

    public ApprovalLevel currentLevelRule() {
        return levels.get(currentLevel - 1);
    }

    public boolean isLastLevel() {
        return currentLevel >= levels.size();
    }
}
