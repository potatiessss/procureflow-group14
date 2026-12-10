package com.procureflow.vendor.controller;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/vendors")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Vendor register(@RequestBody VendorRequest request) {
        return vendorService.registerVendor(request);
    }

    @GetMapping
    public List<Vendor> listVendors() {
        return vendorService.listVendors();
    }

    @GetMapping("/{id}")
    public Vendor getVendor(@PathVariable Long id) {
        return vendorService.getVendor(id);
    }

    // "report" - MANAGER
    @GetMapping("/{id}/performance-report")
    @PreAuthorize("hasRole('MANAGER')")
    public VendorPerformanceReport getPerformanceReport(@PathVariable Long id) {
        return vendorService.getPerformanceReport(id);
    }

    // "onboarding decision" - MANAGER
    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public Vendor approve(@PathVariable Long id) {
        return vendorService.approveVendor(id);
    }

    // "onboarding decision" - MANAGER
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    public Vendor reject(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.rejectVendor(id, body.reason());
    }

    @PostMapping("/{id}/rate")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Vendor rate(@PathVariable Long id, @RequestBody RatingRequest body) {
        return vendorService.rateVendor(id, body.score());
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasRole('MANAGER')")
    public Vendor suspend(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.suspendVendor(id, body.reason());
    }

    @PostMapping("/{id}/reinstate")
    @PreAuthorize("hasRole('MANAGER')")
    public Vendor reinstate(@PathVariable Long id) {
        return vendorService.reinstateVendor(id);
    }

    @PostMapping("/{id}/blacklist")
    @PreAuthorize("hasRole('ADMIN')")
    public Vendor blacklist(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.blacklistVendor(id, body.reason());
    }

    public record ReasonRequest(String reason) {
    }

    public record RatingRequest(int score) {
    }
}
