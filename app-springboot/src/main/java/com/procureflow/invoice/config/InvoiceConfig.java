package com.procureflow.invoice.config;

import com.procureflow.invoice.InvoiceService;
import com.procureflow.invoice.impl.InvoiceRepository;
import com.procureflow.invoice.impl.InvoiceServiceImpl;
import com.procureflow.invoice.impl.PaymentRepository;
import com.procureflow.invoice.repository.InvoiceJpaRepository;
import com.procureflow.invoice.repository.JpaInvoiceRepositoryAdapter;
import com.procureflow.invoice.repository.JpaPaymentRepositoryAdapter;
import com.procureflow.invoice.repository.PaymentJpaRepository;
import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.VendorService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InvoiceConfig {

    @Bean
    public InvoiceRepository invoiceRepository(InvoiceJpaRepository jpaRepository) {
        return new JpaInvoiceRepositoryAdapter(jpaRepository);
    }

    @Bean
    public PaymentRepository paymentRepository(PaymentJpaRepository jpaRepository) {
        return new JpaPaymentRepositoryAdapter(jpaRepository);
    }

    @Bean
    public InvoiceService invoiceService(
            InvoiceRepository invoiceRepository,
            PaymentRepository paymentRepository,
            VendorService vendorService,
            NotificationService notificationService) {
        return new InvoiceServiceImpl(invoiceRepository, paymentRepository, vendorService, notificationService);
    }
}
