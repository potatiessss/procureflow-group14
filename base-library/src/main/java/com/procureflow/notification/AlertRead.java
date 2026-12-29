package com.procureflow.notification;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Records that one user has read one alert. 
 * An alert with no row for a user is UNREAD for that user.
 */
@Entity
@Table(name = "alert_reads", uniqueConstraints = @UniqueConstraint(columnNames = {"alertId", "username"}))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertRead {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long alertId;

    private String username;

    private LocalDateTime readAt;
}
