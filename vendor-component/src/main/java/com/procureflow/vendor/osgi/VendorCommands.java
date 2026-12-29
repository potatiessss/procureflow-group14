package com.procureflow.vendor.osgi;

import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorPerformanceReport;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDate;
import java.util.List;

/**
 * Gogo shell commands for the Vendor demo. Registered through component
 * properties, the mechanism Gogo itself uses to discover command providers -
 * no extra dependency needed beyond the DS annotations already on this module.
 */
@Component(service = VendorCommands.class, property = {
        "osgi.command.scope=vendor",
        "osgi.command.function=list",
        "osgi.command.function=register",
        "osgi.command.function=approve",
        "osgi.command.function=reject",
        "osgi.command.function=rate",
        "osgi.command.function=suspend",
        "osgi.command.function=blacklist",
        "osgi.command.function=reactivate",
        "osgi.command.function=report"
})
public class VendorCommands {

    @Reference
    private VendorService vendorService;

    public void list() {
        for (VendorResponse vendor : vendorService.listVendors()) {
            System.out.printf("%d  %-20s %-10s rating=%.1f (%d)%n",
                    vendor.id(), vendor.name(), vendor.status(), vendor.rating(), vendor.ratingCount());
        }
    }

    public void register(String name, String regNo) {
        // Only name and regNo come from the shell; the rest are demo placeholders.
        VendorRequest request = new VendorRequest(name, regNo, "demo@example.com", "0100000000", "1 Demo Street");
        List<VendorDocument> documents = List.of(
                VendorDocument.builder()
                        .type(DocumentType.BUSINESS_REGISTRATION)
                        .fileName("registration.pdf")
                        .contentType("application/pdf")
                        .sizeBytes(1024)
                        .build(),
                VendorDocument.builder()
                        .type(DocumentType.BANK_DETAILS)
                        .fileName("bank.pdf")
                        .contentType("application/pdf")
                        .sizeBytes(1024)
                        .build());

        VendorResponse vendor = vendorService.registerVendor(request, documents, "gogo-demo");
        System.out.println("Registered vendor " + vendor.id() + " (" + vendor.status() + ")");
    }

    public void approve(long id) {
        VendorResponse vendor = vendorService.approveVendor(id, "gogo-demo");
        System.out.println("Vendor " + id + " is now " + vendor.status());
    }

    public void reject(long id, String... reason) {
        VendorResponse vendor = vendorService.rejectVendor(id, "gogo-demo", join(reason));
        System.out.println("Vendor " + id + " is now " + vendor.status());
    }

    public void rate(long id, long poId, int score) {
        // rateVendor requires a recorded delivery first - the shell has no separate
        // "deliver" command, so record a same-day delivery here to keep this a single step.
        vendorService.recordDelivery(id, poId, LocalDate.now(), LocalDate.now());
        vendorService.rateVendor(id, poId, score, "Rated via Gogo demo", "gogo-demo");
        System.out.println("Vendor " + id + " rated " + score + " for PO " + poId);
    }

    public void suspend(long id, int days) {
        VendorResponse vendor = vendorService.suspendVendor(
                id, "gogo-demo", "Suspended via Gogo demo", LocalDate.now().plusDays(days));
        System.out.println("Vendor " + id + " suspended until " + vendor.suspendedUntil());
    }

    public void blacklist(long id, String... reason) {
        VendorResponse vendor = vendorService.blacklistVendor(id, "gogo-demo", join(reason));
        System.out.println("Vendor " + id + " is now " + vendor.status());
    }

    public void reactivate(long id) {
        VendorResponse vendor = vendorService.reactivateVendor(id, "gogo-demo");
        System.out.println("Vendor " + id + " is now " + vendor.status());
    }

    public void report() {
        VendorPerformanceReport report = vendorService.getPerformanceReport(
                null, LocalDate.of(2000, 1, 1), LocalDate.now());

        if (report.noActivity()) {
            System.out.println("No vendor activity in range.");
            return;
        }

        report.entries().forEach(entry -> System.out.printf(
                "%d  %-20s avgRating=%.1f ratedOrders=%d deliveries=%d onTime=%.0f%% mismatches=%d%n",
                entry.vendorId(), entry.vendorName(), entry.averageRating(), entry.ratedOrderCount(),
                entry.deliveryCount(), entry.onTimeDeliveryRate() * 100, entry.mismatchCount()));
    }

    // Gogo splits the reason on spaces, so join the words back together.
    private static String join(String[] words) {
        return words == null || words.length == 0 ? "No reason given" : String.join(" ", words);
    }
}
