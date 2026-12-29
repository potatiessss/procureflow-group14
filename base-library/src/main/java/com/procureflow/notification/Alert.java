package com.procureflow.notification;

import jakarta.persistence.Column;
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

import java.time.LocalDateTime;

/**
 * One notification shown to users. Stage alerts are addressed to a role;
 * pending task reminders are addressed to one approver by username.
 * Whether a user has read it is kept per user in {@link AlertRead}, 
 * so one user marking a role alert as read does not change it for the others.
 */
@Entity
@Table(name = "alerts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private AlertType alertType;

    private String eventType;

    private String recipientRole;

    private String recipientUsername;

    @Column(columnDefinition = "TEXT")
    private String message;

    private LocalDateTime sentAt;
}
