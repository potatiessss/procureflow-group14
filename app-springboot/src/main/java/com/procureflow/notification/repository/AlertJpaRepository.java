package com.procureflow.notification.repository;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

// Reads and saves rows of the alerts table.
@Repository
public interface AlertJpaRepository extends JpaRepository<Alert, Long> {

    // The alerts sent to this role or directly to this user, newest first.
    // Written out because a derived query would turn a null role into "role IS NULL",
    // which would match every reminder, including those sent to other users.
    @Query("""
            select alert from Alert alert
            where alert.recipientRole = :role or alert.recipientUsername = :username
            order by alert.sentAt desc, alert.id desc
            """)
    List<Alert> findAlertsFor(@Param("role") String role, @Param("username") String username);

    // Counts the alerts of one type sent in a period.
    int countByAlertTypeAndSentAtGreaterThanEqualAndSentAtLessThan(
            AlertType alertType, LocalDateTime periodStart, LocalDateTime periodEnd);
}
