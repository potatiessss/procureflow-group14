package com.procureflow.vendor.scheduler;

import com.procureflow.vendor.VendorService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Runs once a day so suspensions don't need a manual reactivate call once their end date passes. */
@Component
public class VendorSuspensionScheduler {

    private final VendorService vendorService;

    public VendorSuspensionScheduler(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @Scheduled(cron = "0 0 0 * * *")
    public void reactivateExpiredSuspensions() {
        vendorService.reactivateExpiredSuspensions(LocalDate.now());
    }
}
