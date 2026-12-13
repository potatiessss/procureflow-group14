package com.procureflow.purchasing.impl;

import com.procureflow.purchasing.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PurchasingServiceImplTest {

    private PurchasingService service;

    @BeforeEach
    void setUp() {
        service = new PurchasingServiceImpl(
                new InMemoryPurchasingRepository(),
                new FakeVendorService());

        service.createBudget("IT", new BigDecimal("10000"));
    }

    // TC-P01
    @Test
    void testSubmitRequisition() {

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        assertNotNull(requisition.getId());
        assertEquals("PENDING", requisition.getStatus());
        assertEquals(new BigDecimal("5000"),
                requisition.getTotalAmount());
    }

    // TC-P02
    @Test
    void testInsufficientBudget() {

        assertThrows(IllegalArgumentException.class, () -> {
            service.submitRequisition(
                    1L, "IT", "Laptop", 5,
                    new BigDecimal("2500"));
        });
    }

    private Quotation createQuotation(Long vendorId, String price) {

        Quotation quotation = new Quotation();
        quotation.setVendorId(vendorId);
        quotation.setUnitPrice(new BigDecimal(price));

        return quotation;
    }

    // TC-P03
    @Test
    void testCompareQuotations() {

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        List<Quotation> quotations = List.of(
                createQuotation(1L, "2500"),
                createQuotation(2L, "2200"),
                createQuotation(3L, "2400"));

        Quotation best = service.compareQuotations(
                requisition.getId(), quotations);

        assertEquals(2L, best.getVendorId());
        assertEquals(new BigDecimal("2200"), best.getUnitPrice());

        assertEquals("QUOTED",
                service.getRequisition(requisition.getId()).getStatus());
    }

    // TC-P04
    @Test
    void testDuplicateVendors() {

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        List<Quotation> quotations = List.of(
                createQuotation(1L, "2500"),
                createQuotation(1L, "2200"),
                createQuotation(3L, "2400"));

        assertThrows(IllegalArgumentException.class, () -> {
            service.compareQuotations(
                    requisition.getId(), quotations);
        });
    }

    // TC-P05
    @Test
    void testSuspendedVendor() {

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        List<Quotation> quotations = List.of(
                createQuotation(1L, "2500"),
                createQuotation(2L, "2200"),
                createQuotation(4L, "2000"));

        assertThrows(IllegalArgumentException.class, () -> {
            service.compareQuotations(
                    requisition.getId(), quotations);
        });
    }

    private Requisition createQuotedRequisition() {

        Requisition requisition = service.submitRequisition(
                1L, "IT", "Laptop", 2,
                new BigDecimal("2500"));

        List<Quotation> quotations = List.of(
                createQuotation(1L, "2500"),
                createQuotation(2L, "2200"),
                createQuotation(3L, "2400"));

        service.compareQuotations(
                requisition.getId(), quotations);

        return requisition;
    }

    // TC-P06
    @Test
    void testGeneratePurchaseOrder() {

        Requisition requisition = createQuotedRequisition();

        PurchaseOrder order = service.approveRequisition(
                requisition.getId());

        assertNotNull(order.getId());
        assertEquals("ORDERED", order.getStatus());
        assertEquals(2L, order.getVendorId());

        assertEquals(new BigDecimal("4400"),
                order.getTotalAmount());

        assertEquals(new BigDecimal("5600"),
                service.getBudget("IT").getAvailableBudget());
    }

    // TC-P07
    @Test
    void testOrderWithoutApproval() {

        Requisition requisition = createQuotedRequisition();

        assertThrows(IllegalArgumentException.class, () -> {
            service.generatePurchaseOrder(requisition.getId());
        });

        assertEquals(new BigDecimal("10000"),
                service.getBudget("IT").getAvailableBudget());
    }

    // TC-P08
    @Test
    void testDuplicatePurchaseOrder() {

        Requisition requisition = createQuotedRequisition();

        PurchaseOrder firstOrder = service.approveRequisition(
                requisition.getId());

        PurchaseOrder secondOrder = service.generatePurchaseOrder(
                requisition.getId());

        assertEquals(firstOrder.getId(), secondOrder.getId());

        assertEquals(1, service.getAllPurchaseOrders().size());

        assertEquals(new BigDecimal("5600"),
                service.getBudget("IT").getAvailableBudget());
    }
}