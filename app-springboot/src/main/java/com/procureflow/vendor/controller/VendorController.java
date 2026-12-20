package com.procureflow.vendor.controller;

import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.report.VendorReportPdfGenerator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/vendors")
@Tag(name = "Vendors", description = "Module 1 - Vendor Management")
@SecurityRequirement(name = "bearerAuth")
public class VendorController {

    private final VendorService vendorService;
    private final VendorReportPdfGenerator pdfGenerator;

    public VendorController(VendorService vendorService, VendorReportPdfGenerator pdfGenerator) {
        this.vendorService = vendorService;
        this.pdfGenerator = pdfGenerator;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Register a vendor with its business registration and bank details documents (UC1.1)")
    public VendorResponse register(
            @RequestParam String name,
            @RequestParam String registrationNumber,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String address,
            @RequestPart("businessRegistration") MultipartFile businessRegistration,
            @RequestPart("bankDetails") MultipartFile bankDetails,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessRegistrationExpiry,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bankDetailsExpiry,
            Authentication authentication) {

        VendorRequest request = new VendorRequest(name, registrationNumber, email, phone, address);
        List<VendorDocument> documents = List.of(
                toDocument(DocumentType.BUSINESS_REGISTRATION, businessRegistration, businessRegistrationExpiry),
                toDocument(DocumentType.BANK_DETAILS, bankDetails, bankDetailsExpiry));

        return vendorService.registerVendor(request, documents, authentication.getName());
    }

    private VendorDocument toDocument(DocumentType type, MultipartFile file, LocalDate expiryDate) {
        return VendorDocument.builder()
                .type(type)
                .fileName(file.getOriginalFilename())
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .expiryDate(expiryDate)
                .build();
    }

    @GetMapping
    @Operation(summary = "List every vendor, any status")
    public List<VendorResponse> listVendors() {
        return vendorService.listVendors();
    }

    @GetMapping("/approved")
    @Operation(summary = "List only APPROVED vendors (used by Module 2 for quotations)")
    public List<VendorResponse> listApprovedVendors() {
        return vendorService.listApprovedVendors();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a single vendor by id")
    public VendorResponse getVendor(@PathVariable Long id) {
        return vendorService.getVendor(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Approve a PENDING vendor's onboarding (UC1.2)")
    public VendorResponse approve(@PathVariable Long id, Authentication authentication) {
        return vendorService.approveVendor(id, authentication.getName());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Reject a PENDING vendor's onboarding with a reason (UC1.2)")
    public VendorResponse reject(@PathVariable Long id, @RequestBody ReasonRequest body, Authentication authentication) {
        return vendorService.rejectVendor(id, authentication.getName(), body.reason());
    }

    @PostMapping("/{id}/ratings")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Rate an APPROVED vendor for a delivered purchase order (UC1.3)")
    public VendorRating rate(@PathVariable Long id, @RequestBody RatingRequest body, Authentication authentication) {
        return vendorService.rateVendor(id, body.purchaseOrderId(), body.score(), body.comment(), authentication.getName());
    }

    @PostMapping("/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Suspend an APPROVED vendor until a future end date (UC1.4)")
    public VendorResponse suspend(@PathVariable Long id, @RequestBody SuspendRequest body, Authentication authentication) {
        return vendorService.suspendVendor(id, authentication.getName(), body.reason(), body.endDate());
    }

    @PostMapping("/{id}/blacklist")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Permanently blacklist a vendor (UC1.4)")
    public VendorResponse blacklist(@PathVariable Long id, @RequestBody ReasonRequest body, Authentication authentication) {
        return vendorService.blacklistVendor(id, authentication.getName(), body.reason());
    }

    @PostMapping("/{id}/reactivate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reactivate a SUSPENDED vendor back to APPROVED (UC1.4)")
    public VendorResponse reactivate(@PathVariable Long id, Authentication authentication) {
        return vendorService.reactivateVendor(id, authentication.getName());
    }

    @GetMapping("/report")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Vendor performance report for a date range, one vendor or all (UC1.5)")
    public VendorPerformanceReport getPerformanceReport(
            @RequestParam(required = false) Long vendorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return vendorService.getPerformanceReport(vendorId, from, to);
    }

    @GetMapping("/report/pdf")
    @PreAuthorize("hasRole('MANAGER')")
    @Operation(summary = "Same vendor performance report as a downloadable PDF (UC1.5)")
    public ResponseEntity<byte[]> getPerformanceReportPdf(
            @RequestParam(required = false) Long vendorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        VendorPerformanceReport report = vendorService.getPerformanceReport(vendorId, from, to);
        byte[] pdf = pdfGenerator.generate(report);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("vendor-performance-report.pdf").build().toString())
                .body(pdf);
    }

    // The next two let the demo show the Module 2/3 integration before those modules exist.

    @PostMapping("/{id}/deliveries")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Record a delivery for a purchase order (normally called by Module 2)")
    @ResponseStatus(HttpStatus.CREATED)
    public void recordDelivery(@PathVariable Long id, @RequestBody DeliveryRequest body) {
        vendorService.recordDelivery(id, body.purchaseOrderId(), body.expectedDate(), body.receivedDate());
    }

    @PostMapping("/{id}/mismatches")
    @PreAuthorize("hasRole('EMPLOYEE')")
    @Operation(summary = "Record a 3-way match failure for an invoice (normally called by Module 3)")
    @ResponseStatus(HttpStatus.CREATED)
    public void recordInvoiceMismatch(@PathVariable Long id, @RequestBody MismatchRequest body) {
        vendorService.recordInvoiceMismatch(id, body.invoiceId(), body.reason());
    }

    public record ReasonRequest(String reason) {
    }

    public record RatingRequest(Long purchaseOrderId, int score, String comment) {
    }

    public record SuspendRequest(String reason, LocalDate endDate) {
    }

    public record DeliveryRequest(Long purchaseOrderId, LocalDate expectedDate, LocalDate receivedDate) {
    }

    public record MismatchRequest(Long invoiceId, String reason) {
    }
}
