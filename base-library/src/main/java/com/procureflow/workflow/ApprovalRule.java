package com.procureflow.workflow;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * Decides who approves a request. It matches amounts from minAmount up to, but not including, maxAmount.
 * No maxAmount means no upper limit, and no department means any department.
 */
@Entity
@Table(name = "approval_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String requestType;

    private String department;

    @Column(nullable = false)
    private BigDecimal minAmount;

    private BigDecimal maxAmount;

    private boolean active;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "approval_rule_levels", joinColumns = @JoinColumn(name = "rule_id"))
    @OrderColumn(name = "level_index")
    private List<ApprovalLevel> levels;
}
