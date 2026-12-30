package com.procureflow.purchasing.controller;

import com.procureflow.purchasing.*;
import com.workflow.dto.response.UserResponse;
import com.workflow.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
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
    private final UserService userService;

    public PurchasingController(
            PurchasingService service,
            UserService userService) {

        this.service = service;
        this.userService = userService;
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
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public Budget getBudget(@PathVariable String department) {

        return service.getBudget(department);
    }

    // UC2.1 - Submit Purchase Requisition
    @PostMapping("/requisitions")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Requisition submitRequisition(
            @RequestBody RequisitionRequest request,
            Authentication authentication) {

        UserResponse user = userService.getUserByUsername(
                authentication.getName());

        if (!user.active() || user.id() == null) {
            throw new AccessDeniedException(
                    "An active employee account is required");
        }

        if (request.employeeId() != null &&
                !request.employeeId().equals(user.id())) {

            throw new AccessDeniedException(
                    "The employee ID must match the signed-in account");
        }

        return service.submitRequisition(
                user.id(),
                request.department(),
                request.itemName(),
                request.quantity(),
                request.estimatedUnitPrice());
    }

    // View requisition
    @GetMapping("/requisitions/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public Requisition getRequisition(@PathVariable Long id) {

        return service.getRequisition(id);
    }

    // UC2.2 - Compare Vendor Quotations
    @PostMapping("/requisitions/{id}/quotations")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public Quotation compareQuotations(
            @PathVariable Long id,
            @RequestBody List<Quotation> quotations) {

        return service.compareQuotations(id, quotations);
    }

    // UC2.3 - Generate Purchase Order from Approved Requisition
    @PostMapping("/requisitions/{id}/approve")
    @PreAuthorize("hasRole('MANAGER')")
    public PurchaseOrder approveRequisition(
            @PathVariable Long id) {

        return service.approveRequisition(id);
    }

    // UC2.4 - Record Goods Received
    @PostMapping("/orders/{id}/receive")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public GoodsReceipt recordGoodsReceived(
            @PathVariable Long id,
            @RequestBody ReceiptRequest request) {

        return service.recordGoodsReceived(
                id, request.receivedQuantity());
    }

    // UC2.5 - Cancel Purchase Order
    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasRole('MANAGER')")
    public PurchaseOrder cancelPurchaseOrder(
            @PathVariable Long id) {

        return service.cancelPurchaseOrder(id);
    }

    // View all purchase orders
    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public List<PurchaseOrder> getAllPurchaseOrders() {

        return service.getAllPurchaseOrders();
    }

    // View one purchase order
    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    public PurchaseOrder getPurchaseOrder(
            @PathVariable Long id) {

        return service.getPurchaseOrder(id);
    }

    // View goods receipts
    @GetMapping("/orders/{id}/receipts")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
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