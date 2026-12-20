package com.procureflow.vendor.config;

import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.fallback.InMemoryNotificationServiceFallback;
import com.procureflow.vendor.fallback.InMemoryWorkflowServiceFallback;
import com.procureflow.workflow.WorkflowService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Modules 4 and 5 are not built yet. These fallbacks let Vendor run end to
 * end regardless; once a real WorkflowService/NotificationService bean is
 * added (Module 5/4's own @Configuration), @ConditionalOnMissingBean turns
 * the matching fallback off automatically.
 */
@Configuration
public class VendorFallbackConfig {

    @Bean
    @ConditionalOnMissingBean(WorkflowService.class)
    public WorkflowService workflowServiceFallback() {
        return new InMemoryWorkflowServiceFallback();
    }

    @Bean
    @ConditionalOnMissingBean(NotificationService.class)
    public NotificationService notificationServiceFallback() {
        return new InMemoryNotificationServiceFallback();
    }
}
