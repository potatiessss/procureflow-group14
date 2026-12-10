package com.procureflow.vendor.controller;

import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import org.springframework.http.HttpStatus;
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

    @GetMapping("/{id}/performance-report")
    public VendorPerformanceReport getPerformanceReport(@PathVariable Long id) {
        return vendorService.getPerformanceReport(id);
    }

    @PostMapping("/{id}/approve")
    public Vendor approve(@PathVariable Long id) {
        return vendorService.approveVendor(id);
    }

    @PostMapping("/{id}/reject")
    public Vendor reject(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.rejectVendor(id, body.reason());
    }

    @PostMapping("/{id}/rate")
    public Vendor rate(@PathVariable Long id, @RequestBody RatingRequest body) {
        return vendorService.rateVendor(id, body.score());
    }

    @PostMapping("/{id}/suspend")
    public Vendor suspend(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.suspendVendor(id, body.reason());
    }

    @PostMapping("/{id}/blacklist")
    public Vendor blacklist(@PathVariable Long id, @RequestBody ReasonRequest body) {
        return vendorService.blacklistVendor(id, body.reason());
    }

    public record ReasonRequest(String reason) {
    }

    public record RatingRequest(int score) {
    }
}
