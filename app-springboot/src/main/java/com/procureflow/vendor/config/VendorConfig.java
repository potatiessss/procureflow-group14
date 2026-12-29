package com.procureflow.vendor.config;

import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.impl.VendorDeliveryRepository;
import com.procureflow.vendor.impl.VendorDocumentRepository;
import com.procureflow.vendor.impl.VendorDocumentVerifier;
import com.procureflow.vendor.impl.VendorInvoiceMismatchRepository;
import com.procureflow.vendor.impl.VendorRatingRepository;
import com.procureflow.vendor.impl.VendorRepository;
import com.procureflow.vendor.impl.VendorServiceImpl;
import com.procureflow.vendor.repository.JpaVendorDeliveryRepositoryAdapter;
import com.procureflow.vendor.repository.JpaVendorDocumentRepositoryAdapter;
import com.procureflow.vendor.repository.JpaVendorMismatchRepositoryAdapter;
import com.procureflow.vendor.repository.JpaVendorRatingRepositoryAdapter;
import com.procureflow.vendor.repository.JpaVendorRepositoryAdapter;
import com.procureflow.vendor.repository.VendorDeliveryJpaRepository;
import com.procureflow.vendor.repository.VendorDocumentJpaRepository;
import com.procureflow.vendor.repository.VendorJpaRepository;
import com.procureflow.vendor.repository.VendorMismatchJpaRepository;
import com.procureflow.vendor.repository.VendorRatingJpaRepository;
import com.procureflow.workflow.WorkflowService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * This is the one place that wires the Vendor module with Spring: beans are
 * created explicitly and injected by interface, exactly like app-osgi wires
 * the same VendorServiceImpl class through Declarative Services instead.
 */
@Configuration
public class VendorConfig {

    @Bean
    public VendorRepository vendorRepository(VendorJpaRepository jpaRepository) {
        return new JpaVendorRepositoryAdapter(jpaRepository);
    }

    @Bean
    public VendorDocumentRepository vendorDocumentRepository(VendorDocumentJpaRepository jpaRepository) {
        return new JpaVendorDocumentRepositoryAdapter(jpaRepository);
    }

    @Bean
    public VendorRatingRepository vendorRatingRepository(VendorRatingJpaRepository jpaRepository) {
        return new JpaVendorRatingRepositoryAdapter(jpaRepository);
    }

    @Bean
    public VendorDeliveryRepository vendorDeliveryRepository(VendorDeliveryJpaRepository jpaRepository) {
        return new JpaVendorDeliveryRepositoryAdapter(jpaRepository);
    }

    @Bean
    public VendorInvoiceMismatchRepository vendorInvoiceMismatchRepository(VendorMismatchJpaRepository jpaRepository) {
        return new JpaVendorMismatchRepositoryAdapter(jpaRepository);
    }

    @Bean
    public VendorDocumentVerifier vendorDocumentVerifier() {
        return new VendorDocumentVerifier();
    }

    @Bean
    public VendorService vendorService(VendorRepository vendorRepository,
                                        VendorDocumentRepository vendorDocumentRepository,
                                        VendorRatingRepository vendorRatingRepository,
                                        VendorDeliveryRepository vendorDeliveryRepository,
                                        VendorInvoiceMismatchRepository vendorInvoiceMismatchRepository,
                                        WorkflowService workflowService,
                                        NotificationService notificationService,
                                        VendorDocumentVerifier vendorDocumentVerifier) {
        return new VendorServiceImpl(
                vendorRepository,
                vendorDocumentRepository,
                vendorRatingRepository,
                vendorDeliveryRepository,
                vendorInvoiceMismatchRepository,
                workflowService,
                notificationService,
                vendorDocumentVerifier);
    }
}
