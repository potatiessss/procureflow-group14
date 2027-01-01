package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import com.procureflow.workflow.ApprovalStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PurchasingServiceImplTest {
    private PurchasingService service;
    private FakePurchasingServices services;
    private InMemoryPurchasingRepository repository;
    private String actor;

    @BeforeEach
    void setUp() {
        actor = "employee01";
        services = new FakePurchasingServices();
        repository = new InMemoryPurchasingRepository();
        FakeVendorService vendor = new FakeVendorService();
        service = new PurchasingServiceImpl(
                repository, () -> vendor, services::workflow, () -> actor);
        service.createBudget("IT", new BigDecimal("10000"));
    }

    private Quotation createQuotation(Long vendorId, String price) {
        Quotation quotation = new Quotation();
        quotation.setVendorId(vendorId);
        quotation.setUnitPrice(new BigDecimal(price));
        quotation.setExpectedDeliveryDate(LocalDate.of(2030, 1, vendorId.intValue()));
        return quotation;
    }

    private Requisition submit() {
        return service.submitRequisition(1L, "IT", "Laptop", 2, new BigDecimal("2500"));
    }

    private Quotation compare(Requisition req) {
        return service.compareQuotations(req.getId(), List.of(
                createQuotation(1L, "2500"),
                createQuotation(2L, "2200"),
                createQuotation(3L, "2400")));
    }

    private PurchaseOrder approvedOrder() {
        Requisition req = submit();
        compare(req);
        actor = "manager01";
        services.approve(req.getApprovalRequestId(), actor, "Approved");
        return service.approveRequisition(req.getId());
    }

    // TC-P01
    @Test
    void testSubmitRequisition() {
        Requisition req = submit();
        assertNotNull(req.getId());
        assertEquals("PENDING", req.getStatus());
        assertEquals(new BigDecimal("5000"), req.getTotalAmount());
        Long approvalId = service.getRequisition(req.getId()).getApprovalRequestId();
        assertNotNull(approvalId);
        assertEquals(ApprovalStatus.PENDING, services.getStatus(approvalId));
        assertEquals(List.of("REQUISITION_SUBMITTED|MANAGER|Purchase requisition #"
                + req.getId() + " submitted for approval"), services.alerts);
        assertTrue(services.getAuditTrail("REQUISITION", req.getId()).isEmpty());
    }

    // TC-P02
    @Test
    void testInsufficientBudget() {
        assertThrows(IllegalArgumentException.class, () ->
                service.submitRequisition(1L, "IT", "Laptop", 5, new BigDecimal("2500")));
        assertTrue(services.alerts.isEmpty());
    }

    // TC-P03
    @Test
    void testCompareQuotations() {
        Requisition req = submit();
        Quotation best = compare(req);
        assertEquals(2L, best.getVendorId());
        assertEquals(LocalDate.of(2030, 1, 2), best.getExpectedDeliveryDate());
        assertEquals(new BigDecimal("2200"), best.getUnitPrice());
        assertEquals("QUOTED", service.getRequisition(req.getId()).getStatus());
    }

    // TC-P04
    @Test
    void testDuplicateVendors() {
        Requisition req = submit();
        List<Quotation> quotes = List.of(createQuotation(1L, "2500"),
                createQuotation(1L, "2200"), createQuotation(3L, "2400"));
        assertThrows(IllegalArgumentException.class, () ->
                service.compareQuotations(req.getId(), quotes));
    }

    // TC-P05
    @Test
    void testSuspendedVendor() {
        Requisition req = submit();
        List<Quotation> quotes = List.of(createQuotation(1L, "2500"),
                createQuotation(2L, "2200"), createQuotation(4L, "2000"));
        assertThrows(IllegalArgumentException.class, () ->
                service.compareQuotations(req.getId(), quotes));
    }

    // TC-P06
    @Test
    void testGeneratePurchaseOrder() {
        PurchaseOrder order = approvedOrder();
        assertNotNull(order.getId());
        assertEquals("ORDERED", order.getStatus());
        assertEquals(2L, order.getVendorId());
        assertEquals(LocalDate.of(2030, 1, 2), order.getExpectedDeliveryDate());
        assertEquals(new BigDecimal("4400"), order.getTotalAmount());
        assertEquals(new BigDecimal("5600"), service.getBudget("IT").getAvailableBudget());
    }

    private void assertBlocked(Long id) {
        actor = "manager01";
        assertThrows(IllegalArgumentException.class, () -> service.generatePurchaseOrder(id));
        assertThrows(IllegalArgumentException.class, () -> service.approveRequisition(id));
        assertEquals("QUOTED", service.getRequisition(id).getStatus());
        assertTrue(service.getAllPurchaseOrders().isEmpty());
        assertEquals(1, services.alerts.size());
        assertTrue(services.alerts.get(0).startsWith("REQUISITION_SUBMITTED|MANAGER|"));
        assertEquals(new BigDecimal("10000"), service.getBudget("IT").getAvailableBudget());
    }

    // TC-P07
    @Test
    void testOrderWithoutApproval() {
        Requisition req = submit();
        compare(req);
        assertBlocked(req.getId());
    }

    // TC-P08
    @Test
    void testDuplicatePurchaseOrder() {
        PurchaseOrder first = approvedOrder();
        PurchaseOrder second = service.generatePurchaseOrder(first.getRequisitionId());
        assertEquals(first.getId(), second.getId());
        assertEquals(1, service.getAllPurchaseOrders().size());
        assertEquals(new BigDecimal("5600"), service.getBudget("IT").getAvailableBudget());
        var audits = services.getAuditTrail("PURCHASE_ORDER", first.getId());
        assertEquals(1, audits.size());
        assertEquals("manager01", audits.get(0).actor());
        assertEquals(2, services.alerts.size());
        assertTrue(services.alerts.get(1).startsWith("PURCHASE_ORDER_CREATED|EMPLOYEE|"));
    }

    // TC-P15
    @Test
    void testRejectedApproval() {
        Requisition req = submit();
        compare(req);
        services.reject(req.getApprovalRequestId(), "manager01", "Rejected");
        assertBlocked(req.getId());
    }

    // TC-P16
    @Test
    void testMissingApprovalLink() {
        Requisition req = submit();
        compare(req);
        Requisition saved = service.getRequisition(req.getId());
        saved.setApprovalRequestId(null);
        repository.saveRequisition(saved);
        assertBlocked(req.getId());
    }

    // TC-P17
    @Test
    void testMissingQuotationDate() {
        Requisition req = submit();
        Quotation incomplete = createQuotation(3L, "2400");
        incomplete.setExpectedDeliveryDate(null);
        assertThrows(IllegalArgumentException.class, () ->
                service.compareQuotations(req.getId(), List.of(
                        createQuotation(1L, "2500"), createQuotation(2L, "2200"), incomplete)));
        assertEquals("PENDING", service.getRequisition(req.getId()).getStatus());
        assertTrue(repository.findQuotationsByRequisitionId(req.getId()).isEmpty());
    }
}
