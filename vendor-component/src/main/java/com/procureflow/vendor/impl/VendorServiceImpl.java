package com.procureflow.vendor.impl;

import com.procureflow.notification.NotificationService;
import com.procureflow.vendor.Vendor;
import com.procureflow.vendor.VendorDelivery;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorInvoiceMismatch;
import com.procureflow.vendor.VendorPerformanceEntry;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRating;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.procureflow.vendor.VendorStatus;
import com.procureflow.vendor.exception.AlreadyRatedException;
import com.procureflow.vendor.exception.CannotReactivateException;
import com.procureflow.vendor.exception.DeliveryNotRecordedException;
import com.procureflow.vendor.exception.DuplicateVendorException;
import com.procureflow.vendor.exception.InvalidDateRangeException;
import com.procureflow.vendor.exception.InvalidVendorStateException;
import com.procureflow.vendor.exception.VendorValidationException;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Plain implementation holding all Vendor business rules. No Spring, no
 * OSGi - every dependency is passed in through the constructor so either
 * wrapping can supply its own persistence and the real/fallback Workflow
 * and Notification services.
 */
public class VendorServiceImpl implements VendorService {

    private final VendorRepository vendorRepository;
    private final VendorDocumentRepository documentRepository;
    private final VendorRatingRepository ratingRepository;
    private final VendorDeliveryRepository deliveryRepository;
    private final VendorInvoiceMismatchRepository mismatchRepository;
    private final WorkflowService workflowService;
    private final NotificationService notificationService;
    private final VendorDocumentVerifier documentVerifier;

    public VendorServiceImpl(VendorRepository vendorRepository,
                              VendorDocumentRepository documentRepository,
                              VendorRatingRepository ratingRepository,
                              VendorDeliveryRepository deliveryRepository,
                              VendorInvoiceMismatchRepository mismatchRepository,
                              WorkflowService workflowService,
                              NotificationService notificationService,
                              VendorDocumentVerifier documentVerifier) {
        this.vendorRepository = vendorRepository;
        this.documentRepository = documentRepository;
        this.ratingRepository = ratingRepository;
        this.deliveryRepository = deliveryRepository;
        this.mismatchRepository = mismatchRepository;
        this.workflowService = workflowService;
        this.notificationService = notificationService;
        this.documentVerifier = documentVerifier;
    }

    @Override
    public VendorResponse registerVendor(VendorRequest request, List<VendorDocument> documents, String officer) {
        requireFieldsPresent(request);

        if (vendorRepository.findByRegistrationNumber(request.registrationNumber()).isPresent()) {
            throw new DuplicateVendorException(request.registrationNumber());
        }

        documentVerifier.verify(documents);

        Vendor vendor = Vendor.builder()
                .name(request.name())
                .registrationNumber(request.registrationNumber())
                .email(request.email())
                .phone(request.phone())
                .address(request.address())
                .status(VendorStatus.PENDING)
                .rating(0.0)
                .ratingCount(0)
                .createdAt(LocalDateTime.now())
                .build();
        vendor = vendorRepository.save(vendor);

        for (VendorDocument document : documents) {
            document.setVendorId(vendor.getId());
            documentRepository.save(document);
        }

        Long approvalRequestId = workflowService.startApproval(
                "VENDOR_ONBOARDING", vendor.getId(), BigDecimal.ZERO, "PROCUREMENT", officer);
        vendor.setApprovalRequestId(approvalRequestId);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", vendor.getId(), "REGISTERED", officer,
                "Vendor registered: " + vendor.getName());

        return VendorResponse.from(vendor);
    }

    @Override
    public VendorResponse approveVendor(Long id, String manager) {
        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() != VendorStatus.PENDING) {
            throw new InvalidVendorStateException("approved", vendor.getStatus());
        }

        // Module 5 decides first, so the vendor is not saved as APPROVED if the approval is refused.
        workflowService.approve(vendor.getApprovalRequestId(), manager, "Vendor onboarding approved");

        vendor.setStatus(VendorStatus.APPROVED);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", id, "APPROVED", manager, "Vendor onboarding approved");
        notificationService.sendAlert("VENDOR_APPROVED", "EMPLOYEE",
                "Vendor " + vendor.getName() + " was approved");

        return VendorResponse.from(vendor);
    }

    @Override
    public VendorResponse rejectVendor(Long id, String manager, String reason) {
        requireNonBlank(reason, "Rejection reason is required");

        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() != VendorStatus.PENDING) {
            throw new InvalidVendorStateException("rejected", vendor.getStatus());
        }

        workflowService.reject(vendor.getApprovalRequestId(), manager, reason);

        vendor.setStatus(VendorStatus.REJECTED);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", id, "REJECTED", manager, reason);
        notificationService.sendAlert("VENDOR_REJECTED", "EMPLOYEE",
                "Vendor " + vendor.getName() + " was rejected: " + reason);

        return VendorResponse.from(vendor);
    }

    @Override
    public VendorRating rateVendor(Long vendorId, Long purchaseOrderId, int score, String comment, String officer) {
        Vendor vendor = findVendorById(vendorId);
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new InvalidVendorStateException("rated", vendor.getStatus());
        }

        deliveryRepository.findByVendorIdAndPurchaseOrderId(vendorId, purchaseOrderId)
                .orElseThrow(() -> new DeliveryNotRecordedException(vendorId, purchaseOrderId));

        ratingRepository.findByVendorIdAndPurchaseOrderId(vendorId, purchaseOrderId)
                .ifPresent(existing -> {
                    throw new AlreadyRatedException(existing);
                });

        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Rating score must be between 1 and 5");
        }

        VendorRating rating = VendorRating.builder()
                .vendorId(vendorId)
                .purchaseOrderId(purchaseOrderId)
                .score(score)
                .comment(comment)
                .ratedBy(officer)
                .ratedAt(LocalDateTime.now())
                .build();
        rating = ratingRepository.save(rating);

        double newAverage = (vendor.getRating() * vendor.getRatingCount() + score) / (vendor.getRatingCount() + 1);
        vendor.setRating(newAverage);
        vendor.setRatingCount(vendor.getRatingCount() + 1);
        vendorRepository.save(vendor);

        return rating;
    }

    @Override
    public VendorResponse suspendVendor(Long id, String admin, String reason, LocalDate endDate) {
        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() != VendorStatus.APPROVED) {
            throw new InvalidVendorStateException("suspended", vendor.getStatus());
        }
        requireNonBlank(reason, "Suspension reason is required");
        if (endDate == null || !endDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Suspension end date must be in the future");
        }

        vendor.setStatus(VendorStatus.SUSPENDED);
        vendor.setSuspendedUntil(endDate);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", id, "SUSPENDED", admin, reason);
        notificationService.sendAlert("VENDOR_SUSPENDED", "EMPLOYEE",
                "Vendor " + vendor.getName() + " was suspended until " + endDate + ": " + reason);

        return VendorResponse.from(vendor);
    }

    @Override
    public VendorResponse blacklistVendor(Long id, String admin, String reason) {
        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() != VendorStatus.APPROVED && vendor.getStatus() != VendorStatus.SUSPENDED) {
            throw new InvalidVendorStateException("blacklisted", vendor.getStatus());
        }
        requireNonBlank(reason, "Blacklist reason is required");

        vendor.setStatus(VendorStatus.BLACKLISTED);
        vendor.setSuspendedUntil(null);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", id, "BLACKLISTED", admin, reason);
        notificationService.sendAlert("VENDOR_BLACKLISTED", "EMPLOYEE",
                "Vendor " + vendor.getName() + " was blacklisted: " + reason);

        return VendorResponse.from(vendor);
    }

    @Override
    public VendorResponse reactivateVendor(Long id, String actor) {
        Vendor vendor = findVendorById(id);
        if (vendor.getStatus() == VendorStatus.BLACKLISTED) {
            throw new CannotReactivateException(id);
        }
        if (vendor.getStatus() != VendorStatus.SUSPENDED) {
            throw new InvalidVendorStateException("reactivated", vendor.getStatus());
        }

        vendor.setStatus(VendorStatus.APPROVED);
        vendor.setSuspendedUntil(null);
        vendor = vendorRepository.save(vendor);

        notificationService.recordAudit("VENDOR", id, "REACTIVATED", actor, "Vendor reactivated");
        notificationService.sendAlert("VENDOR_REACTIVATED", "EMPLOYEE",
                "Vendor " + vendor.getName() + " was reactivated");

        return VendorResponse.from(vendor);
    }

    @Override
    public void reactivateExpiredSuspensions(LocalDate today) {
        for (Vendor vendor : vendorRepository.findAll()) {
            if (vendor.getStatus() == VendorStatus.SUSPENDED
                    && vendor.getSuspendedUntil() != null
                    && !vendor.getSuspendedUntil().isAfter(today)) {
                vendor.setStatus(VendorStatus.APPROVED);
                vendor.setSuspendedUntil(null);
                vendorRepository.save(vendor);

                notificationService.recordAudit("VENDOR", vendor.getId(), "REACTIVATED", "SYSTEM",
                        "Suspension period ended");
                notificationService.sendAlert("VENDOR_REACTIVATED", "EMPLOYEE",
                        "Vendor " + vendor.getName() + " was automatically reactivated");
            }
        }
    }

    @Override
    public VendorPerformanceReport getPerformanceReport(Long vendorIdOrNull, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new InvalidDateRangeException(from, to);
        }

        List<Vendor> vendors = vendorIdOrNull != null
                ? List.of(findVendorById(vendorIdOrNull))
                : vendorRepository.findAll();

        List<VendorPerformanceEntry> entries = new ArrayList<>();
        for (Vendor vendor : vendors) {
            List<VendorRating> ratings = ratingRepository.findAll().stream()
                    .filter(r -> r.getVendorId().equals(vendor.getId()))
                    .filter(r -> isWithin(r.getRatedAt().toLocalDate(), from, to))
                    .toList();

            List<VendorDelivery> deliveries = deliveryRepository.findAll().stream()
                    .filter(d -> d.getVendorId().equals(vendor.getId()))
                    .filter(d -> isWithin(d.getReceivedDate(), from, to))
                    .toList();

            List<VendorInvoiceMismatch> mismatches = mismatchRepository.findAll().stream()
                    .filter(m -> m.getVendorId().equals(vendor.getId()))
                    .filter(m -> isWithin(m.getRecordedAt().toLocalDate(), from, to))
                    .toList();

            if (ratings.isEmpty() && deliveries.isEmpty() && mismatches.isEmpty()) {
                continue;
            }

            double averageRating = ratings.stream().mapToInt(VendorRating::getScore).average().orElse(0.0);
            long onTime = deliveries.stream()
                    .filter(d -> !d.getReceivedDate().isAfter(d.getExpectedDate()))
                    .count();
            double onTimeRate = deliveries.isEmpty() ? 0.0 : (double) onTime / deliveries.size();

            entries.add(new VendorPerformanceEntry(
                    vendor.getId(),
                    vendor.getName(),
                    averageRating,
                    ratings.size(),
                    deliveries.size(),
                    onTimeRate,
                    mismatches.size()
            ));
        }

        entries.sort(Comparator.comparingDouble(VendorPerformanceEntry::averageRating).reversed());

        return new VendorPerformanceReport(from, to, entries.isEmpty(), entries);
    }

    @Override
    public VendorResponse getVendor(Long id) {
        return VendorResponse.from(findVendorById(id));
    }

    @Override
    public List<VendorResponse> listVendors() {
        return vendorRepository.findAll().stream().map(VendorResponse::from).toList();
    }

    @Override
    public List<VendorResponse> listApprovedVendors() {
        return vendorRepository.findAll().stream()
                .filter(vendor -> vendor.getStatus() == VendorStatus.APPROVED)
                .map(VendorResponse::from)
                .toList();
    }

    @Override
    public boolean isVendorActive(Long id) {
        return vendorRepository.findById(id)
                .map(vendor -> vendor.getStatus() == VendorStatus.APPROVED)
                .orElse(false);
    }

    @Override
    public void recordDelivery(Long vendorId, Long purchaseOrderId, LocalDate expectedDate, LocalDate receivedDate) {
        findVendorById(vendorId);

        VendorDelivery delivery = VendorDelivery.builder()
                .vendorId(vendorId)
                .purchaseOrderId(purchaseOrderId)
                .expectedDate(expectedDate)
                .receivedDate(receivedDate)
                .build();
        deliveryRepository.save(delivery);
    }

    @Override
    public void recordInvoiceMismatch(Long vendorId, Long invoiceId, String reason) {
        findVendorById(vendorId);

        VendorInvoiceMismatch mismatch = VendorInvoiceMismatch.builder()
                .vendorId(vendorId)
                .invoiceId(invoiceId)
                .reason(reason)
                .recordedAt(LocalDateTime.now())
                .build();
        mismatchRepository.save(mismatch);
    }

    private Vendor findVendorById(Long id) {
        return vendorRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Vendor not found: " + id));
    }

    private void requireFieldsPresent(VendorRequest request) {
        List<String> emptyFields = new ArrayList<>();
        if (isBlank(request.name())) {
            emptyFields.add("name");
        }
        if (isBlank(request.registrationNumber())) {
            emptyFields.add("registrationNumber");
        }
        if (isBlank(request.email())) {
            emptyFields.add("email");
        }
        if (isBlank(request.phone())) {
            emptyFields.add("phone");
        }
        if (isBlank(request.address())) {
            emptyFields.add("address");
        }
        if (!emptyFields.isEmpty()) {
            throw new VendorValidationException(emptyFields);
        }
    }

    private void requireNonBlank(String value, String message) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(message);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Inclusive on both ends - a report "from 1 Jan to 31 Jan" should cover the whole 31st.
    private boolean isWithin(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }
}
