package com.procureflow.notification.repository;

import com.procureflow.notification.ReminderLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

// Reads and saves rows of the reminder_logs table.
@Repository
public interface ReminderLogJpaRepository extends JpaRepository<ReminderLog, Long> {

    // True if the approver was reminded about this task at or after the given time.
    boolean existsByApprovalRequestIdAndApproverAndRemindedAtGreaterThanEqual(
            Long approvalRequestId, String approver, LocalDateTime since);
}
