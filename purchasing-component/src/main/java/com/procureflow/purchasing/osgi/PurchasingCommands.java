package com.procureflow.purchasing.osgi;

import com.procureflow.purchasing.Budget;
import com.procureflow.purchasing.GoodsReceipt;
import com.procureflow.purchasing.PurchaseOrder;
import com.procureflow.purchasing.PurchasingService;
import com.procureflow.purchasing.Quotation;
import com.procureflow.purchasing.Requisition;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Gogo adapter. PurchasingService owns validation and all state changes. */
@Component(service = PurchasingCommands.class, property = {
        "osgi.command.scope=purchasing",
        "osgi.command.function=usage",
        "osgi.command.function=budget",
        "osgi.command.function=submit",
        "osgi.command.function=request",
        "osgi.command.function=compare",
        "osgi.command.function=generate",
        "osgi.command.function=list",
        "osgi.command.function=receive",
        "osgi.command.function=cancel"
})
public class PurchasingCommands {
    @Reference
    private PurchasingService purchasing;

    public void usage() {
        System.out.println("""
                purchasing:budget DEPARTMENT
                purchasing:submit EMPLOYEE_ID DEPARTMENT "ITEM" QUANTITY UNIT_PRICE
                purchasing:request REQUISITION_ID
                purchasing:compare REQUISITION_ID "VENDOR:PRICE:YYYY-MM-DD" "VENDOR:PRICE:YYYY-MM-DD" "VENDOR:PRICE:YYYY-MM-DD"
                purchasing:generate REQUISITION_ID  (requires Module 5 approval)
                purchasing:list
                purchasing:receive ORDER_ID QUANTITY
                purchasing:cancel ORDER_ID""");
    }

    public void budget(String department) {
        Budget b = purchasing.getBudget(department);
        System.out.printf("%s | Total RM %.2f | Available RM %.2f%n",
                b.getDepartment(), b.getTotalBudget(), b.getAvailableBudget());
    }

    public void submit(long employeeId, String department, String item,
                       int quantity, String unitPrice) {
        printRequest(purchasing.submitRequisition(employeeId, department, item,
                quantity, new BigDecimal(unitPrice)));
    }

    public void request(long requisitionId) {
        printRequest(purchasing.getRequisition(requisitionId));
    }

    private void printRequest(Requisition r) {
        System.out.printf("Requisition %d | %s | %s x %d | RM %.2f | Approval ID %s%n",
                r.getId(), r.getStatus(), r.getItemName(), r.getQuantity(),
                r.getTotalAmount(), r.getApprovalRequestId());
    }

    public void compare(long requisitionId, String first, String second, String third) {
        Quotation best = purchasing.compareQuotations(requisitionId,
                List.of(quote(first), quote(second), quote(third)));
        System.out.printf("Selected vendor %d | RM %.2f per unit | Expected %s%n",
                best.getVendorId(), best.getUnitPrice(), best.getExpectedDeliveryDate());
    }

    private Quotation quote(String input) {
        String[] parts = input.split(":", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Use VENDOR_ID:UNIT_PRICE:YYYY-MM-DD");
        }
        Quotation q = new Quotation();
        q.setVendorId(Long.valueOf(parts[0]));
        q.setUnitPrice(new BigDecimal(parts[1]));
        q.setExpectedDeliveryDate(LocalDate.parse(parts[2]));
        return q;
    }

    public void generate(long requisitionId) {
        printOrder(purchasing.generatePurchaseOrder(requisitionId));
    }

    public void list() {
        List<PurchaseOrder> orders = purchasing.getAllPurchaseOrders();
        if (orders.isEmpty()) {
            System.out.println("No purchase orders.");
        }
        orders.forEach(this::printOrder);
    }

    public void receive(long orderId, int quantity) {
        GoodsReceipt receipt = purchasing.recordGoodsReceived(orderId, quantity);
        System.out.printf("Receipt %d | Received %d on %s%n", receipt.getId(),
                receipt.getReceivedQuantity(), receipt.getReceivedDate());
        printOrder(purchasing.getPurchaseOrder(orderId));
    }

    public void cancel(long orderId) {
        printOrder(purchasing.cancelPurchaseOrder(orderId));
    }

    private void printOrder(PurchaseOrder order) {
        System.out.printf("PO %d | %s | Vendor %d | %s | Received %d/%d | RM %.2f | Expected %s%n",
                order.getId(), order.getStatus(), order.getVendorId(), order.getItemName(),
                order.getReceivedQuantity(), order.getQuantity(), order.getTotalAmount(),
                order.getExpectedDeliveryDate());
    }
}
