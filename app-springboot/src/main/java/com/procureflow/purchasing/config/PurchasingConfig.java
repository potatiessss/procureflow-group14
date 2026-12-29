package com.procureflow.purchasing.config;

import com.procureflow.purchasing.PurchasingService;
import com.procureflow.purchasing.impl.PurchasingRepository;
import com.procureflow.purchasing.impl.PurchasingServiceImpl;
import com.procureflow.purchasing.repository.*;
import com.procureflow.vendor.VendorService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
    public PurchasingService purchasingService(
            PurchasingRepository repository,
            VendorService vendorService) {

        return new PurchasingServiceImpl(
                repository, vendorService);
    }
}