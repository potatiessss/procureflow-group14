package com.workflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

// Scan the original workflow application and all ProcureFlow components.
@SpringBootApplication
@ComponentScan(basePackages = {
    "com.workflow",
    "com.procureflow"
})
@EntityScan(basePackages = {
    "com.workflow.entity",
    "com.procureflow.vendor",
    "com.procureflow.purchasing",
    "com.procureflow.invoice",
    "com.procureflow.notification",
    "com.procureflow.workflow"
})
@EnableJpaRepositories(basePackages = {
    "com.workflow.repository",
    "com.procureflow.vendor.repository",
    "com.procureflow.purchasing.repository",
    "com.procureflow.invoice.repository",
    "com.procureflow.notification.repository",
    "com.procureflow.workflow.repository"
})
@EnableJpaAuditing
@EnableScheduling
public class WorkflowApprovalApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkflowApprovalApplication.class, args);
    }
}
