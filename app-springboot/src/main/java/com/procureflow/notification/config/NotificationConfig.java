package com.procureflow.notification.config;

import com.procureflow.notification.NotificationService;
import com.procureflow.notification.impl.AlertRuleRepository;
import com.procureflow.notification.impl.AuditRepository;
import com.procureflow.notification.impl.MonthlyReportRepository;
import com.procureflow.notification.impl.NotificationRepository;
import com.procureflow.notification.impl.NotificationServiceImpl;
import com.procureflow.notification.impl.ReportPdfExporter;
import com.procureflow.notification.impl.UserRoleLookup;
import com.procureflow.notification.repository.AlertJpaRepository;
import com.procureflow.notification.repository.AlertReadJpaRepository;
import com.procureflow.notification.repository.AlertRuleJpaRepository;
import com.procureflow.notification.repository.AuditLogJpaRepository;
import com.procureflow.notification.repository.JpaAlertRuleRepositoryAdapter;
import com.procureflow.notification.repository.JpaAuditRepositoryAdapter;
import com.procureflow.notification.repository.JpaMonthlyReportRepositoryAdapter;
import com.procureflow.notification.repository.JpaNotificationRepositoryAdapter;
import com.procureflow.notification.repository.JpaUserRoleLookupAdapter;
import com.procureflow.notification.repository.MonthlyReportJpaRepository;
import com.procureflow.notification.repository.ReminderLogJpaRepository;
import com.workflow.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Clock;

// The place that wires the Notification module with Spring.
@Configuration
public class NotificationConfig {

    @Bean
    public NotificationRepository notificationRepository(AlertJpaRepository alertJpaRepository,
                                                         AlertReadJpaRepository alertReadJpaRepository,
                                                         ReminderLogJpaRepository reminderLogJpaRepository) {
        return new JpaNotificationRepositoryAdapter(alertJpaRepository, alertReadJpaRepository, reminderLogJpaRepository);
    }

    @Bean
    public AlertRuleRepository alertRuleRepository(AlertRuleJpaRepository jpaRepository) {
        return new JpaAlertRuleRepositoryAdapter(jpaRepository);
    }

    @Bean
    public AuditRepository auditRepository(AuditLogJpaRepository jpaRepository) {
        return new JpaAuditRepositoryAdapter(jpaRepository);
    }

    @Bean
    public MonthlyReportRepository monthlyReportRepository(MonthlyReportJpaRepository jpaRepository) {
        return new JpaMonthlyReportRepositoryAdapter(jpaRepository);
    }

    @Bean
    public UserRoleLookup userRoleLookup(UserRepository userRepository) {
        return new JpaUserRoleLookupAdapter(userRepository);
    }

    // VendorFallbackConfig steps aside only if this bean is registered before it is checked.
    // @Primary makes sure the real service is the one injected whatever the scan order.
    @Bean
    @Primary
    public NotificationService notificationService(NotificationRepository notificationRepository,
                                                   AlertRuleRepository alertRuleRepository,
                                                   AuditRepository auditRepository,
                                                   MonthlyReportRepository monthlyReportRepository,
                                                   UserRoleLookup userRoleLookup,
                                                   ReportPdfExporter reportPdfExporter) {
        return new NotificationServiceImpl(
                notificationRepository,
                alertRuleRepository,
                auditRepository,
                monthlyReportRepository,
                userRoleLookup,
                reportPdfExporter,
                Clock.systemDefaultZone());
    }
}
