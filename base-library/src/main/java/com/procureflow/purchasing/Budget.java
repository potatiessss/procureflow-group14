package com.procureflow.purchasing;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "department_budgets")
public class Budget {

    @Id
    private String department;

    private BigDecimal totalBudget;
    private BigDecimal availableBudget;

    public Budget() {
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public BigDecimal getTotalBudget() {
        return totalBudget;
    }

    public void setTotalBudget(BigDecimal totalBudget) {
        this.totalBudget = totalBudget;
    }

    public BigDecimal getAvailableBudget() {
        return availableBudget;
    }

    public void setAvailableBudget(BigDecimal availableBudget) {
        this.availableBudget = availableBudget;
    }
}