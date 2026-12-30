package com.procureflow.purchasing.config;

import com.procureflow.notification.NotificationService;
import com.procureflow.purchasing.PurchasingService;
import com.procureflow.purchasing.impl.PurchasingRepository;
import com.procureflow.purchasing.impl.PurchasingServiceImpl;
import com.procureflow.purchasing.impl.PurchasingWorkflow;
import com.procureflow.purchasing.repository.*;
import com.procureflow.vendor.VendorService;
import com.procureflow.workflow.WorkflowService;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.math.BigDecimal;

@Configuration
public class PurchasingConfig {

    @Bean
    public PurchasingRepository purchasingRepository(
            RequisitionJpaRepository requisitionRepository,
            QuotationJpaRepository quotationRepository,
            PurchaseOrderJpaRepository orderRepository,
            GoodsReceiptJpaRepository receiptRepository,
            BudgetJpaRepository budgetRepository) {

        return new JpaPurchasingRepositoryAdapter(
                requisitionRepository,
                quotationRepository,
                orderRepository,
                receiptRepository,
                budgetRepository);
    }

    @Bean
    public PurchasingWorkflow purchasingWorkflow(
            WorkflowService workflowService,
            NotificationService notificationService) {

        return new PurchasingWorkflow(workflowService, notificationService);
    }

    @Bean
    public PurchasingService purchasingService(
            PurchasingRepository repository,
            VendorService vendorService,
            PurchasingWorkflow purchasingWorkflow) {

        return new PurchasingServiceImpl(
                repository, () -> vendorService, () -> purchasingWorkflow,
                PurchasingConfig::currentUsername);
    }

    // Resolve the user for each request, never when the singleton bean is created.
    private static String currentUsername() {
        Authentication user = SecurityContextHolder.getContext().getAuthentication();
        if (user == null || !user.isAuthenticated() ||
                user instanceof AnonymousAuthenticationToken) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Authenticated user required");
        }
        return user.getName();
    }

    @Bean
    public ApplicationRunner seedPurchasingBudget(
            PurchasingRepository repository,
            PurchasingService service) {

        return args -> {
            if (repository.findBudgetByDepartment("IT") == null) {
                service.createBudget("IT", new BigDecimal("10000.00"));
            }
        };
    }
}
