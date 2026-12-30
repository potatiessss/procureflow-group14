package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoodsReceiptTest {
    private PurchasingService service;
    private FakePurchasingServices services;
    private InMemoryPurchasingRepository repository;
    private String actor;
    private PurchaseOrder order;
    private FakeVendorService vendor;

    @BeforeEach
    void setUp() {
        actor = "employee01";
        services = new FakePurchasingServices();
        repository = new InMemoryPurchasingRepository();
        vendor = new FakeVendorService();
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

    // TC-P09
    @Test
    void testPartialDelivery() {
        GoodsReceipt receipt = service.recordGoodsReceived(order.getId(), 1);
        assertNotNull(receipt.getId());
        assertEquals(1, receipt.getReceivedQuantity());
        PurchaseOrder updated = service.getPurchaseOrder(order.getId());
        assertEquals(1, updated.getReceivedQuantity());
        assertEquals("PARTIALLY_RECEIVED", updated.getStatus());
        assertTrue(vendor.getDeliveries().isEmpty());
    }

    // TC-P10
    @Test
    void testCompleteDelivery() {
        service.recordGoodsReceived(order.getId(), 1);
        assertTrue(vendor.getDeliveries().isEmpty());
        GoodsReceipt last = service.recordGoodsReceived(order.getId(), 1);
        assertDelivery(last);
        PurchaseOrder updated = service.getPurchaseOrder(order.getId());
        assertEquals(2, updated.getReceivedQuantity());
        assertEquals("RECEIVED", updated.getStatus());
        assertEquals(2, service.getGoodsReceipts(order.getId()).size());
    }

    // TC-P11
    @Test
    void testExcessDelivery() {
        assertThrows(IllegalArgumentException.class, () ->
                service.recordGoodsReceived(order.getId(), 3));
        assertTrue(vendor.getDeliveries().isEmpty());
        assertEquals(0, service.getPurchaseOrder(order.getId()).getReceivedQuantity());
    }

    private void assertDelivery(GoodsReceipt receipt) {
        assertNotNull(receipt.getReceivedDate());
        assertEquals(1, vendor.getDeliveries().size());
        var delivery = vendor.getDeliveries().get(0);
        assertEquals(2L, delivery.vendorId());
        assertEquals(order.getId(), delivery.purchaseOrderId());
        assertEquals(LocalDate.of(2030, 1, 2), delivery.expectedDate());
        assertEquals(receipt.getReceivedDate(), delivery.receivedDate());
    }

    // TC-P18
    @Test
    void testFullDeliveryAndRepeatAttempt() {
        GoodsReceipt receipt = service.recordGoodsReceived(order.getId(), 2);
        assertDelivery(receipt);
        assertThrows(IllegalArgumentException.class, () ->
                service.recordGoodsReceived(order.getId(), 1));
        assertDelivery(receipt);
    }

    // TC-P19
    @Test
    void testCancelledOrderDoesNotReportDelivery() {
        service.cancelPurchaseOrder(order.getId());
        assertThrows(IllegalArgumentException.class, () ->
                service.recordGoodsReceived(order.getId(), 1));
        assertTrue(vendor.getDeliveries().isEmpty());
    }
}
