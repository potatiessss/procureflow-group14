package com.procureflow.workflow.config;

import com.procureflow.notification.NotificationService;
import com.procureflow.workflow.WorkflowService;
import com.procureflow.workflow.impl.ApprovalRequestRepository;
import com.procureflow.workflow.impl.ApprovalRuleRepository;
import com.procureflow.workflow.impl.DefaultApprovalRules;
import com.procureflow.workflow.impl.DelegationRepository;
import com.procureflow.workflow.impl.UserDirectory;
import com.procureflow.workflow.impl.WorkflowServiceImpl;
import com.procureflow.workflow.repository.ApprovalRequestJpaRepository;
import com.procureflow.workflow.repository.ApprovalRuleJpaRepository;
import com.procureflow.workflow.repository.DelegationJpaRepository;
import com.procureflow.workflow.repository.JpaApprovalRequestRepositoryAdapter;
import com.procureflow.workflow.repository.JpaApprovalRuleRepositoryAdapter;
import com.procureflow.workflow.repository.JpaDelegationRepositoryAdapter;
import com.procureflow.workflow.repository.JpaUserDirectoryAdapter;
import com.workflow.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;

/** Wires the Workflow module with Spring, as WorkflowServiceComponent does with Declarative Services. */
@Configuration
public class WorkflowConfig {

    @Bean
    public ApprovalRequestRepository approvalRequestRepository(ApprovalRequestJpaRepository jpaRepository) {
        return new JpaApprovalRequestRepositoryAdapter(jpaRepository);
    }

    @Bean
    public ApprovalRuleRepository approvalRuleRepository(ApprovalRuleJpaRepository jpaRepository) {
        ApprovalRuleRepository repository = new JpaApprovalRuleRepositoryAdapter(jpaRepository);
        DefaultApprovalRules.addIfEmpty(repository);
        return repository;
    }

    @Bean
    public DelegationRepository delegationRepository(DelegationJpaRepository jpaRepository) {
        return new JpaDelegationRepositoryAdapter(jpaRepository);
    }

    @Bean
    public UserDirectory userDirectory(UserRepository userRepository) {
        return new JpaUserDirectoryAdapter(userRepository);
    }

    // @Primary makes sure this service is injected instead of Vendor's fallback, whatever the scan order.
    @Bean
    @Primary
    public WorkflowService approvalWorkflowService(ApprovalRequestRepository approvalRequestRepository,
                                                   ApprovalRuleRepository approvalRuleRepository,
                                                   DelegationRepository delegationRepository,
                                                   UserDirectory userDirectory,
                                                   NotificationService notificationService) {
        return new WorkflowServiceImpl(
                approvalRequestRepository,
                approvalRuleRepository,
                delegationRepository,
                userDirectory,
                notificationService,
                Clock.systemDefaultZone());
    }
}
