package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GoodsReceiptTest {

    private PurchasingService service;
    private PurchaseOrder order;

    @BeforeEach
    void setUp() {

        service = new PurchasingServiceImpl(
                new InMemoryPurchasingRepository(),
                new FakeVendorService());

        service.createBudget("IT", new BigDecimal("10000"));

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        Quotation q1 = new Quotation();
        q1.setVendorId(1L);
        q1.setUnitPrice(new BigDecimal("2500"));

        Quotation q2 = new Quotation();
        q2.setVendorId(2L);
        q2.setUnitPrice(new BigDecimal("2200"));

        Quotation q3 = new Quotation();
        q3.setVendorId(3L);
        q3.setUnitPrice(new BigDecimal("2400"));

        service.compareQuotations(
                requisition.getId(), List.of(q1, q2, q3));

        order = service.approveRequisition(requisition.getId());
    }

    // TC-P09
    @Test
    void testPartialDelivery() {

        GoodsReceipt receipt = service.recordGoodsReceived(
                order.getId(), 1);

        assertNotNull(receipt.getId());
        assertEquals(1, receipt.getReceivedQuantity());

        PurchaseOrder updated = service.getPurchaseOrder(order.getId());

        assertEquals(1, updated.getReceivedQuantity());
        assertEquals("PARTIALLY_RECEIVED", updated.getStatus());
    }

    // TC-P10
    @Test
    void testCompleteDelivery() {

        service.recordGoodsReceived(order.getId(), 1);
        service.recordGoodsReceived(order.getId(), 1);

        PurchaseOrder updated = service.getPurchaseOrder(order.getId());

        assertEquals(2, updated.getReceivedQuantity());
        assertEquals("RECEIVED", updated.getStatus());

        assertEquals(2,
                service.getGoodsReceipts(order.getId()).size());
    }

    // TC-P11
    @Test
    void testExcessDelivery() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.recordGoodsReceived(order.getId(), 3);
        });

        assertEquals(0,
                service.getPurchaseOrder(order.getId())
                        .getReceivedQuantity());
    }
}