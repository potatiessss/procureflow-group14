# purchasing-component

**Owner:** Saufi Husna
**Module:** 2 - Purchase Requisition & Ordering
**Status:** Built

## Use cases

- UC2.1 Submit a requisition with a budget check
- UC2.2 Compare 3 vendor quotations
- UC2.3 Generate a PO from an approved requisition
- UC2.4 Record goods received
- UC2.5 Cancel a PO and release the budget

## Links to other modules

- Module 1: quotations only accept vendors from `listApprovedVendors()`, and a fully received PO calls `recordDelivery(...)`.
- Module 4: creating a PO calls `recordAudit(...)` and `sendAlert(...)`.
- Module 5: a requisition calls `startApproval("PURCHASE_REQUISITION", ...)`, and a PO is only created when `getStatus(...)` is `APPROVED`.

## Spring Boot endpoints

All under `/api/purchasing`. The IT department budget is added at startup.

| Method | Path | Use case | Role |
|---|---|---|---|
| POST | `/budgets` | Add a department budget | ADMIN |
| GET | `/budgets/{department}` | View a budget | any logged-in user |
| POST | `/requisitions` | Submit a requisition (UC2.1) | EMPLOYEE |
| GET | `/requisitions/{id}` | View a requisition | any logged-in user |
| POST | `/requisitions/{id}/quotations` | Compare 3 quotations (UC2.2) | EMPLOYEE |
| POST | `/requisitions/{id}/approve` | Generate the PO after Module 5 approval (UC2.3) | MANAGER |
| POST | `/orders/{id}/receive` | Record goods received (UC2.4) | EMPLOYEE |
| POST | `/orders/{id}/cancel` | Cancel a PO (UC2.5) | MANAGER |
| GET | `/orders` | List POs | any logged-in user |
| GET | `/orders/{id}` | View a PO | any logged-in user |
| GET | `/orders/{id}/receipts` | List goods receipts of a PO | any logged-in user |

## Gogo commands

Scope `purchasing`. Run `purchasing:usage` to see the arguments of each command.

`budget`, `submit`, `request`, `compare`, `generate`, `list`, `receive`, `cancel`
