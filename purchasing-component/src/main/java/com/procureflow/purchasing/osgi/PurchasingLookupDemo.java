package com.procureflow.purchasing.osgi;

import com.procureflow.purchasing.Budget;
import com.procureflow.purchasing.PurchasingService;
import com.procureflow.purchasing.Requisition;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

import java.math.BigDecimal;

@Component(
    service = PurchasingLookupDemo.class,
    immediate = true,
    property = {
        "osgi.command.scope=purchasing",
        "osgi.command.function=budget",
        "osgi.command.function=submit"
    }
)
public class PurchasingLookupDemo {

    @Reference
    private PurchasingService purchasingService;

    // Create department budget
    public String budget(String department, String amount) {

        Budget budget = purchasingService.createBudget(
                department,
                new BigDecimal(amount));

        return "Department: " + department
                + "\nAvailable Budget: RM "
                + budget.getAvailableBudget();
    }

    // UC2.1 Submit purchase requisition
    public String submit(long employeeId,
                         String department,
                         String itemName,
                         int quantity,
                         String unitPrice) {

        Requisition request = purchasingService.submitRequisition(
                employeeId,
                department,
                itemName,
                quantity,
                new BigDecimal(unitPrice));

        return "Requisition ID: " + request.getId()
                + "\nItem: " + itemName
                + "\nQuantity: " + quantity
                + "\nTotal Amount: RM " + request.getTotalAmount()
                + "\nStatus: " + request.getStatus();
    }
}