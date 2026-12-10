package com.procureflow.vendor.config;

import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.impl.VendorRepository;
import com.procureflow.vendor.impl.VendorServiceImpl;
import com.procureflow.vendor.repository.JpaVendorRepositoryAdapter;
import com.procureflow.vendor.repository.VendorJpaRepository;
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
    public VendorService vendorService(VendorRepository vendorRepository) {
        return new VendorServiceImpl(vendorRepository);
    }
}
