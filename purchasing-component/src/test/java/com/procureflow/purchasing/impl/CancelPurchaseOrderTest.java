package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CancelPurchaseOrderTest {
    private PurchasingService service;
    private FakePurchasingServices services;
    private InMemoryPurchasingRepository repository;
    private String actor;
    private PurchaseOrder order;

    @BeforeEach
    void setUp() {
        actor = "employee01";
        services = new FakePurchasingServices();
        repository = new InMemoryPurchasingRepository();
        FakeVendorService vendor = new FakeVendorService();
        service = new PurchasingServiceImpl(
                repository, () -> vendor, services::workflow, () -> actor);
        service.createBudget("IT", new BigDecimal("10000"));
        order = approvedOrder();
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

    // TC-P12
    @Test
    void testCancelOrder() {
        PurchaseOrder cancelled = service.cancelPurchaseOrder(order.getId());
        assertEquals("CANCELLED", cancelled.getStatus());
        var trail = services.getAuditTrail("PURCHASE_ORDER", order.getId());
        assertEquals(2, trail.size());
        assertEquals("CANCELLED", trail.get(1).action());
        assertEquals("manager01", trail.get(1).actor());
        assertTrue(services.getAuditTrail("REQUISITION", order.getRequisitionId()).isEmpty());
        assertEquals(new BigDecimal("10000"), service.getBudget("IT").getAvailableBudget());
        assertEquals("CANCELLED", service.getRequisition(order.getRequisitionId()).getStatus());
    }

    // TC-P13
    @Test
    void testCancelAfterDelivery() {
        service.recordGoodsReceived(order.getId(), 1);
        assertThrows(IllegalArgumentException.class, () -> service.cancelPurchaseOrder(order.getId()));
        assertEquals(1, services.getAuditTrail("PURCHASE_ORDER", order.getId()).size());
        assertEquals(new BigDecimal("5600"), service.getBudget("IT").getAvailableBudget());
    }

    // TC-P14
    @Test
    void testCancelTwice() {
        service.cancelPurchaseOrder(order.getId());
        assertThrows(IllegalArgumentException.class, () -> service.cancelPurchaseOrder(order.getId()));
        assertEquals(new BigDecimal("10000"), service.getBudget("IT").getAvailableBudget());
        assertEquals(2, services.getAuditTrail("PURCHASE_ORDER", order.getId()).size());
    }
}
