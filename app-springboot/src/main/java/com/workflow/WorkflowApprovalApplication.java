package com.workflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {
    "com.workflow",
    "com.procureflow"
})
@EntityScan(basePackages = {
    "com.workflow.entity",
    "com.procureflow.vendor",
    "com.procureflow.purchasing"
})
@EnableJpaRepositories(basePackages = {
    "com.workflow.repository",
    "com.procureflow.vendor.repository",
    "com.procureflow.purchasing.repository"
})
@EnableJpaAuditing
public class WorkflowApprovalApplication {

    public static void main(String[] args) {
        SpringApplication.run(WorkflowApprovalApplication.class, args);
    }
}