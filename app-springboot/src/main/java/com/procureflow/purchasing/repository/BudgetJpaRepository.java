package com.procureflow.purchasing.repository;

import com.procureflow.purchasing.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetJpaRepository
        extends JpaRepository<Budget, String> {
}