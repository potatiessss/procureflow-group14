package com.procureflow.vendor;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Plain entity shared by both wrappings. {@code ratingCount} is not in the
 * original brief's field list, but is needed to keep {@code rating} a true
 * running average rather than overwriting it on every call.
 */
@Entity
@Table(name = "vendors")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Vendor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String registrationNumber;

    private String email;

    private String phone;

    private String address;

    @Enumerated(EnumType.STRING)
    private VendorStatus status;

    private double rating;

    private int ratingCount;

    // Id of the approval request raised with WorkflowService for onboarding.
    private Long approvalRequestId;

    // Only set while status is SUSPENDED; cleared on reactivate/blacklist.
    private LocalDate suspendedUntil;

    private LocalDateTime createdAt;
}
