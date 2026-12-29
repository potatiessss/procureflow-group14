package com.procureflow.purchasing.controller;

import com.procureflow.purchasing.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/purchasing")
@SecurityRequirement(name = "bearerAuth")
@Transactional
public class PurchasingController {

    private final PurchasingService service;

    public PurchasingController(PurchasingService service) {
        this.service = service;
    }

    // Create department budget
    @PostMapping("/budgets")
    @PreAuthorize("hasRole('ADMIN')")
    public Budget createBudget(@RequestBody BudgetRequest request) {

        return service.createBudget(
                request.department(),
                request.totalBudget());
    }

    // View department budget
    @GetMapping("/budgets/{department}")
    public Budget getBudget(@PathVariable String department) {
        return service.getBudget(department);
    }

    // UC2.1 - Submit requisition
    @PostMapping("/requisitions")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Requisition submitRequisition(
            @RequestBody RequisitionRequest request) {

        return service.submitRequisition(
                request.employeeId(),
                request.department(),
                request.itemName(),
                request.quantity(),
                request.estimatedUnitPrice());
    }

    // View requisition
    @GetMapping("/requisitions/{id}")
    public Requisition getRequisition(@PathVariable Long id) {
        return service.getRequisition(id);
    }

    // UC2.2 - Compare quotations
    @PostMapping("/requisitions/{id}/quotations")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Quotation compareQuotations(
            @PathVariable Long id,
            @RequestBody List<Quotation> quotations) {

        return service.compareQuotations(id, quotations);
    }

    // UC2.3 - Approve and generate purchase order
    @PostMapping("/requisitions/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public PurchaseOrder approveRequisition(@PathVariable Long id) {

        return service.approveRequisition(id);
    }

    // UC2.4 - Record goods received
    @PostMapping("/orders/{id}/receive")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoodsReceipt recordGoodsReceived(
            @PathVariable Long id,
            @RequestBody ReceiptRequest request) {

        return service.recordGoodsReceived(
                id, request.receivedQuantity());
    }

    // UC2.5 - Cancel purchase order
    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasRole('MANAGER')")
    public PurchaseOrder cancelPurchaseOrder(
            @PathVariable Long id) {

        return service.cancelPurchaseOrder(id);
    }

    // View all purchase orders
    @GetMapping("/orders")
    public List<PurchaseOrder> getAllPurchaseOrders() {
        return service.getAllPurchaseOrders();
    }

    // View one purchase order
    @GetMapping("/orders/{id}")
    public PurchaseOrder getPurchaseOrder(@PathVariable Long id) {
        return service.getPurchaseOrder(id);
    }

    // View goods receipts
    @GetMapping("/orders/{id}/receipts")
    public List<GoodsReceipt> getGoodsReceipts(
            @PathVariable Long id) {

        return service.getGoodsReceipts(id);
    }

    // Return a readable error message
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleError(
            IllegalArgumentException exception) {

        return Map.of("error", exception.getMessage());
    }

    public record BudgetRequest(
            String department,
            BigDecimal totalBudget) {
    }

    public record RequisitionRequest(
            Long employeeId,
            String department,
            String itemName,
            int quantity,
            BigDecimal estimatedUnitPrice) {
    }

    public record ReceiptRequest(int receivedQuantity) {
    }
}