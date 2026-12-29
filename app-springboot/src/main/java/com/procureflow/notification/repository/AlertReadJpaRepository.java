package com.procureflow.notification.repository;

import com.procureflow.notification.AlertRead;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

// Reads and saves rows of the alert_reads table.
@Repository
public interface AlertReadJpaRepository extends JpaRepository<AlertRead, Long> {

    // Everything this user has marked as read.
    List<AlertRead> findByUsername(String username);
}
